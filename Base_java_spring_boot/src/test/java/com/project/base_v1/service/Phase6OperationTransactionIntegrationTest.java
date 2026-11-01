package com.project.base_v1.service;

import com.project.base_v1.dto.request.operation.ReviewReturnRequest;
import com.project.base_v1.dto.request.operation.ReviewTransferRequest;
import com.project.base_v1.entity.*;
import com.project.base_v1.enums.*;
import com.project.base_v1.repository.*;
import com.project.base_v1.service.impl.ReturnServiceImpl;
import com.project.base_v1.service.impl.TransferServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DataJpaTest
@ActiveProfiles("test")
@Import({TransferServiceImpl.class, ReturnServiceImpl.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class Phase6OperationTransactionIntegrationTest {
    @Autowired TransferService transferService;
    @Autowired ReturnService returnService;
    @Autowired UserRepository userRepository;
    @Autowired BuildingRepository buildingRepository;
    @Autowired FloorRepository floorRepository;
    @Autowired RoomRepository roomRepository;
    @Autowired BedRepository bedRepository;
    @Autowired RegistrationRepository registrationRepository;
    @Autowired RoomAssignmentRepository assignmentRepository;
    @Autowired ContractRepository contractRepository;
    @Autowired InvoiceRepository invoiceRepository;
    @Autowired TransferRequestRepository transferRepository;
    @Autowired ReturnRequestRepository returnRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired ViolationRepository violationRepository;
    @MockitoBean UserProfileRepository profileRepository;
    @MockitoBean AuditLogService auditLogService;
    @MockitoBean NotificationService notificationService;

    @BeforeEach
    void cleanDatabase() {
        notificationRepository.deleteAll();
        violationRepository.deleteAll();
        returnRepository.deleteAll();
        transferRepository.deleteAll();
        invoiceRepository.deleteAll();
        contractRepository.deleteAll();
        assignmentRepository.deleteAll();
        registrationRepository.deleteAll();
        bedRepository.deleteAll();
        roomRepository.deleteAll();
        floorRepository.deleteAll();
        buildingRepository.deleteAll();
        userRepository.deleteAll();
        SecurityContextHolder.clearContext();
        reset(auditLogService, notificationService, profileRepository);
    }

    @Test
    void transferNotificationFailure_rollsBackRoomsBedsAssignmentAndContract() {
        Fixture fixture = fixture("TRANSFER");
        TransferRequest request = transferRepository.save(TransferRequest.builder().id(UUID.randomUUID())
                .requestCode("CP-ROLLBACK").user(fixture.student()).fromAssignment(fixture.assignment())
                .requestedRoom(fixture.targetRoom()).reason("Cần đổi phòng").status(TransferStatus.PENDING).build());
        authenticate(fixture.staff().getUsername());
        doThrow(new IllegalStateException("notification unavailable")).when(notificationService)
                .create(any(User.class), anyString(), anyString(), anyString(), any(UUID.class));

        assertThrows(IllegalStateException.class, () -> transferService.review(request.getId(),
                new ReviewTransferRequest(true, fixture.targetBed().getId(), "Đủ điều kiện")));

        assertEquals(1, assignmentRepository.count());
        assertEquals(1, registrationRepository.count());
        assertEquals(AssignmentStatus.ACTIVE, assignmentRepository.findById(fixture.assignment().getId()).orElseThrow().getStatus());
        assertEquals(BedStatus.OCCUPIED, bedRepository.findById(fixture.oldBed().getId()).orElseThrow().getStatus());
        assertEquals(BedStatus.AVAILABLE, bedRepository.findById(fixture.targetBed().getId()).orElseThrow().getStatus());
        assertEquals(1, roomRepository.findById(fixture.oldRoom().getId()).orElseThrow().getCurrentOccupancy());
        assertEquals(0, roomRepository.findById(fixture.targetRoom().getId()).orElseThrow().getCurrentOccupancy());
        assertEquals(fixture.assignment().getId(), contractRepository.findById(fixture.contract().getId()).orElseThrow().getAssignment().getId());
        assertEquals(TransferStatus.PENDING, transferRepository.findById(request.getId()).orElseThrow().getStatus());
    }

    @Test
    void returnNotificationFailure_rollsBackAssignmentContractBedAndRoom() {
        Fixture fixture = fixture("RETURN");
        ReturnRequest request = returnRepository.save(ReturnRequest.builder().id(UUID.randomUUID())
                .requestCode("TP-ROLLBACK").user(fixture.student()).assignment(fixture.assignment())
                .contract(fixture.contract()).requestedReturnDate(LocalDate.now()).reason("Kết thúc nội trú")
                .status(ReturnStatus.PENDING).build());
        authenticate(fixture.staff().getUsername());
        doThrow(new IllegalStateException("notification unavailable")).when(notificationService)
                .create(any(User.class), anyString(), anyString(), anyString(), any(UUID.class));

        assertThrows(IllegalStateException.class, () -> returnService.review(request.getId(),
                new ReviewReturnRequest(true, "Phòng đạt yêu cầu", BigDecimal.ZERO, null, "Đã kiểm tra")));

        assertEquals(AssignmentStatus.ACTIVE, assignmentRepository.findById(fixture.assignment().getId()).orElseThrow().getStatus());
        assertEquals(ContractStatus.ACTIVE, contractRepository.findById(fixture.contract().getId()).orElseThrow().getStatus());
        assertEquals(BedStatus.OCCUPIED, bedRepository.findById(fixture.oldBed().getId()).orElseThrow().getStatus());
        assertEquals(1, roomRepository.findById(fixture.oldRoom().getId()).orElseThrow().getCurrentOccupancy());
        assertEquals(ReturnStatus.PENDING, returnRepository.findById(request.getId()).orElseThrow().getStatus());
    }

    @Test
    void returnWithOutstandingDebt_doesNotReleaseRoomOrTerminateContract() {
        Fixture fixture = fixture("DEBT");
        invoiceRepository.save(Invoice.builder().id(UUID.randomUUID()).invoiceCode("HD-DEBT")
                .user(fixture.student()).contract(fixture.contract()).billingPeriod(LocalDate.now().withDayOfMonth(1))
                .dueDate(LocalDate.now().plusDays(10)).subtotal(new BigDecimal("100000"))
                .discount(BigDecimal.ZERO).fineAmount(BigDecimal.ZERO).totalAmount(new BigDecimal("100000"))
                .paidAmount(BigDecimal.ZERO).status(InvoiceStatus.ISSUED).issuedAt(Instant.now()).build());
        ReturnRequest request = returnRepository.save(ReturnRequest.builder().id(UUID.randomUUID())
                .requestCode("TP-DEBT").user(fixture.student()).assignment(fixture.assignment())
                .contract(fixture.contract()).requestedReturnDate(LocalDate.now()).status(ReturnStatus.PENDING).build());
        authenticate(fixture.staff().getUsername());

        var response = returnService.review(request.getId(),
                new ReviewReturnRequest(true, "Đã kiểm tra", BigDecimal.ZERO, null, null));

        assertEquals(ReturnStatus.DEBT_PENDING, response.status());
        assertEquals(0, response.outstandingDebt().compareTo(new BigDecimal("100000.00")));
        assertEquals(AssignmentStatus.ACTIVE, assignmentRepository.findById(fixture.assignment().getId()).orElseThrow().getStatus());
        assertEquals(ContractStatus.ACTIVE, contractRepository.findById(fixture.contract().getId()).orElseThrow().getStatus());
        assertEquals(BedStatus.OCCUPIED, bedRepository.findById(fixture.oldBed().getId()).orElseThrow().getStatus());
    }

    private Fixture fixture(String suffix) {
        User staff = userRepository.save(User.builder().id(UUID.randomUUID()).username("staff-" + suffix)
                .email("staff-" + suffix + "@ktx.test").password("encoded").role(UserRole.STAFF).build());
        User student = userRepository.save(User.builder().id(UUID.randomUUID()).username("student-" + suffix)
                .email("student-" + suffix + "@ktx.test").password("encoded").role(UserRole.USER).build());
        Building building = buildingRepository.save(Building.builder().id(UUID.randomUUID()).code("B-" + suffix)
                .name("Tòa " + suffix).genderType(GenderType.MALE).totalFloors(1).build());
        Floor floor = floorRepository.save(Floor.builder().id(UUID.randomUUID()).building(building).floorNumber(1).build());
        Room oldRoom = roomRepository.save(Room.builder().id(UUID.randomUUID()).floor(floor).building(building)
                .roomNumber("101-" + suffix).roomType(RoomType.STANDARD_8).capacity(8).genderType(GenderType.MALE)
                .status(RoomStatus.AVAILABLE).currentOccupancy(1).build());
        Room targetRoom = roomRepository.save(Room.builder().id(UUID.randomUUID()).floor(floor).building(building)
                .roomNumber("102-" + suffix).roomType(RoomType.STANDARD_8).capacity(8).genderType(GenderType.MALE)
                .status(RoomStatus.AVAILABLE).currentOccupancy(0).build());
        Bed oldBed = bedRepository.save(Bed.builder().id(UUID.randomUUID()).room(oldRoom).bedNumber("01").status(BedStatus.OCCUPIED).build());
        Bed targetBed = bedRepository.save(Bed.builder().id(UUID.randomUUID()).room(targetRoom).bedNumber("01").status(BedStatus.AVAILABLE).build());
        Registration registration = registrationRepository.save(Registration.builder().id(UUID.randomUUID()).user(student)
                .requestedRoomType(RoomType.STANDARD_8).requestedGenderType(GenderType.MALE)
                .preferredStartDate(LocalDate.now().minusMonths(1)).preferredEndDate(LocalDate.now().plusMonths(6))
                .status(RegistrationStatus.APPROVED).build());
        RoomAssignment assignment = assignmentRepository.save(RoomAssignment.builder().id(UUID.randomUUID())
                .registration(registration).user(student).bed(oldBed).startDate(LocalDate.now().minusMonths(1))
                .endDate(LocalDate.now().plusMonths(6)).status(AssignmentStatus.ACTIVE).assignedBy(staff).build());
        Contract contract = contractRepository.save(Contract.builder().id(UUID.randomUUID()).contractCode("KTX-" + suffix)
                .user(student).assignment(assignment).startDate(LocalDate.now().minusMonths(1))
                .endDate(LocalDate.now().plusMonths(6)).rentalPrice(new BigDecimal("500000"))
                .deposit(new BigDecimal("500000")).status(ContractStatus.ACTIVE).build());
        return new Fixture(staff, student, oldRoom, targetRoom, oldBed, targetBed, assignment, contract);
    }

    private void authenticate(String username) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(username, null));
    }

    private record Fixture(User staff, User student, Room oldRoom, Room targetRoom, Bed oldBed, Bed targetBed,
                           RoomAssignment assignment, Contract contract) {}
}
