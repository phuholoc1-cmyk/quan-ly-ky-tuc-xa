package com.project.base_v1.service;

import com.project.base_v1.dto.request.assignment.CreateAssignmentRequest;
import com.project.base_v1.entity.*;
import com.project.base_v1.enums.*;
import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.repository.*;
import com.project.base_v1.service.impl.RoomAssignmentServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@DataJpaTest
@ActiveProfiles("test")
@Import(RoomAssignmentServiceImpl.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class RoomAssignmentTransactionIntegrationTest {
    @Autowired RoomAssignmentService service;
    @Autowired UserRepository userRepository;
    @Autowired BuildingRepository buildingRepository;
    @Autowired FloorRepository floorRepository;
    @Autowired RoomRepository roomRepository;
    @Autowired BedRepository bedRepository;
    @Autowired RegistrationRepository registrationRepository;
    @Autowired RoomAssignmentRepository assignmentRepository;
    @MockitoBean ContractRepository contractRepository;
    @MockitoBean UserProfileRepository profileRepository;
    @MockitoBean AuditLogService auditLogService;
    @MockitoBean SimpMessagingTemplate messagingTemplate;

    @BeforeEach
    void cleanDatabase() {
        assignmentRepository.deleteAll();
        registrationRepository.deleteAll();
        bedRepository.deleteAll();
        roomRepository.deleteAll();
        floorRepository.deleteAll();
        buildingRepository.deleteAll();
        userRepository.deleteAll();
        SecurityContextHolder.clearContext();
    }

    @Test
    void twoStaffAssignSameBed_onlyOneTransactionSucceeds() throws Exception {
        Fixture fixture = fixture("CONCURRENT");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<Boolean> first = assignTask(fixture.firstRegistrationId(), fixture.bedId(), ready, start);
            Callable<Boolean> second = assignTask(fixture.secondRegistrationId(), fixture.bedId(), ready, start);
            Future<Boolean> firstResult = executor.submit(first);
            Future<Boolean> secondResult = executor.submit(second);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            int successes = (firstResult.get(10, TimeUnit.SECONDS) ? 1 : 0)
                    + (secondResult.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successes);
            assertEquals(1, assignmentRepository.count());
            assertEquals(BedStatus.OCCUPIED, bedRepository.findById(fixture.bedId()).orElseThrow().getStatus());
            assertEquals(1, roomRepository.findById(fixture.roomId()).orElseThrow().getCurrentOccupancy());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void assignmentFailure_rollsBackAssignmentBedAndRoom() {
        Fixture fixture = fixture("ROLLBACK");
        doThrow(new IllegalStateException("audit unavailable")).when(auditLogService).log(any(), any());
        authenticate();

        assertThrows(IllegalStateException.class, () -> service.assign(new CreateAssignmentRequest(
                fixture.firstRegistrationId(), fixture.bedId(), LocalDate.now(), null)));

        assertEquals(0, assignmentRepository.count());
        assertEquals(BedStatus.AVAILABLE, bedRepository.findById(fixture.bedId()).orElseThrow().getStatus());
        assertEquals(0, roomRepository.findById(fixture.roomId()).orElseThrow().getCurrentOccupancy());
    }

    private Callable<Boolean> assignTask(UUID registrationId, UUID bedId, CountDownLatch ready, CountDownLatch start) {
        return () -> {
            authenticate();
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
                service.assign(new CreateAssignmentRequest(registrationId, bedId, LocalDate.now(), null));
                return true;
            } catch (BusinessException exception) {
                assertTrue(exception.getErrorCode() == com.project.base_v1.exception.ErrorCode.BED_NOT_AVAILABLE
                        || exception.getErrorCode() == com.project.base_v1.exception.ErrorCode.ACTIVE_ASSIGNMENT_EXISTS);
                return false;
            } finally {
                SecurityContextHolder.clearContext();
            }
        };
    }

    private Fixture fixture(String suffix) {
        User staff = userRepository.save(User.builder().id(UUID.randomUUID()).username("staff-" + suffix)
                .email("staff-" + suffix + "@ktx.test").password("encoded").role(UserRole.STAFF).build());
        User first = userRepository.save(User.builder().id(UUID.randomUUID()).username("student-a-" + suffix)
                .email("student-a-" + suffix + "@ktx.test").password("encoded").role(UserRole.USER).build());
        User second = userRepository.save(User.builder().id(UUID.randomUUID()).username("student-b-" + suffix)
                .email("student-b-" + suffix + "@ktx.test").password("encoded").role(UserRole.USER).build());
        Building building = buildingRepository.save(Building.builder().id(UUID.randomUUID()).code("B-" + suffix)
                .name("Tòa " + suffix).genderType(GenderType.MALE).totalFloors(1).build());
        Floor floor = floorRepository.save(Floor.builder().id(UUID.randomUUID()).building(building).floorNumber(1).build());
        Room room = roomRepository.save(Room.builder().id(UUID.randomUUID()).floor(floor).building(building)
                .roomNumber("101-" + suffix).roomType(RoomType.STANDARD_8).capacity(8)
                .genderType(GenderType.MALE).status(RoomStatus.AVAILABLE).currentOccupancy(0).build());
        Bed bed = bedRepository.save(Bed.builder().id(UUID.randomUUID()).room(room).bedNumber("01").status(BedStatus.AVAILABLE).build());
        Registration firstRegistration = registrationRepository.save(approvedRegistration(first));
        Registration secondRegistration = registrationRepository.save(approvedRegistration(second));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(staff.getUsername(), null));
        return new Fixture(firstRegistration.getId(), secondRegistration.getId(), bed.getId(), room.getId(), staff.getUsername());
    }

    private Registration approvedRegistration(User user) {
        return Registration.builder().id(UUID.randomUUID()).user(user).requestedRoomType(RoomType.STANDARD_8)
                .requestedGenderType(GenderType.MALE).preferredStartDate(LocalDate.now())
                .status(RegistrationStatus.APPROVED).build();
    }

    private void authenticate() {
        String staffUsername = userRepository.findAll().stream().filter(user -> user.getRole() == UserRole.STAFF)
                .reduce((left, right) -> right).orElseThrow().getUsername();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(staffUsername, null));
    }

    private record Fixture(UUID firstRegistrationId, UUID secondRegistrationId, UUID bedId, UUID roomId,
                           String staffUsername) {}
}
