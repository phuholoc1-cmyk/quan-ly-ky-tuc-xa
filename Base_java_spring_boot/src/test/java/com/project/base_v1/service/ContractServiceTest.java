package com.project.base_v1.service;

import com.project.base_v1.dto.request.contract.CreateContractRequest;
import com.project.base_v1.dto.request.contract.RenewContractRequest;
import com.project.base_v1.dto.request.contract.TerminateContractRequest;
import com.project.base_v1.dto.response.contract.ContractResponse;
import com.project.base_v1.entity.*;
import com.project.base_v1.enums.*;
import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.exception.ErrorCode;
import com.project.base_v1.repository.*;
import com.project.base_v1.service.impl.ContractServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContractServiceTest {
    @Mock ContractRepository contractRepository;
    @Mock RoomAssignmentRepository assignmentRepository;
    @Mock BedRepository bedRepository;
    @Mock RoomRepository roomRepository;
    @Mock UserRepository userRepository;
    @Mock UserProfileRepository profileRepository;
    @Mock AuditLogService auditLogService;

    @BeforeEach
    void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("staff", null));
    }

    @Test
    void create_rejectsInvalidDateRange() {
        ContractServiceImpl service = service();
        LocalDate date = LocalDate.now();
        UUID assignmentId = UUID.randomUUID();
        when(assignmentRepository.findDetailedById(assignmentId))
                .thenReturn(Optional.of(RoomAssignment.builder().id(assignmentId).status(AssignmentStatus.ACTIVE).build()));

        BusinessException exception = assertThrows(BusinessException.class, () -> service.create(
                new CreateContractRequest(assignmentId, date, date, BigDecimal.ZERO)));

        assertEquals(ErrorCode.INVALID_CONTRACT_DATES, exception.getErrorCode());
    }

    @Test
    void activate_rejectsSecondActiveContractForUser() {
        User student = User.builder().id(UUID.randomUUID()).username("student").email("student@edu.vn")
                .role(UserRole.USER).status(AccountStatus.ACTIVE).build();
        RoomAssignment assignment = RoomAssignment.builder().id(UUID.randomUUID()).user(student)
                .status(AssignmentStatus.ACTIVE).build();
        Contract contract = Contract.builder().id(UUID.randomUUID()).user(student).assignment(assignment)
                .startDate(LocalDate.now()).endDate(LocalDate.now().plusMonths(6))
                .rentalPrice(BigDecimal.TEN).deposit(BigDecimal.ZERO).status(ContractStatus.DRAFT).build();
        when(contractRepository.findById(contract.getId())).thenReturn(Optional.of(contract));
        when(contractRepository.existsByUserIdAndStatus(student.getId(), ContractStatus.ACTIVE)).thenReturn(true);

        BusinessException exception = assertThrows(BusinessException.class, () -> service().activate(contract.getId()));

        assertEquals(ErrorCode.ACTIVE_CONTRACT_EXISTS, exception.getErrorCode());
        verify(contractRepository, never()).save(any());
    }

    @Test
    void create_rejectsContractWhenAssignmentIsNotActive() {
        RoomAssignment assignment = RoomAssignment.builder().id(UUID.randomUUID()).status(AssignmentStatus.ENDED).build();
        when(assignmentRepository.findDetailedById(assignment.getId())).thenReturn(Optional.of(assignment));

        BusinessException exception = assertThrows(BusinessException.class, () -> service().create(
                new CreateContractRequest(assignment.getId(), LocalDate.now(), LocalDate.now().plusMonths(1), BigDecimal.ZERO)));

        assertEquals(ErrorCode.INVALID_CONTRACT_TRANSITION, exception.getErrorCode());
    }

    @Test
    void uat_createActivateRenewTerminate_releasesBedAndRoom() {
        LocalDate start = LocalDate.of(2026, 10, 1);
        LocalDate firstEnd = LocalDate.of(2027, 3, 31);
        LocalDate renewedEnd = LocalDate.of(2027, 6, 30);
        User staff = User.builder().id(UUID.randomUUID()).username("staff").email("staff@edu.vn")
                .password("encoded").role(UserRole.STAFF).status(AccountStatus.ACTIVE).build();
        User student = User.builder().id(UUID.randomUUID()).username("student").email("student@edu.vn")
                .password("encoded").role(UserRole.USER).status(AccountStatus.ACTIVE).build();
        Building building = Building.builder().id(UUID.randomUUID()).code("A").name("Tòa A")
                .genderType(GenderType.MALE).totalFloors(10).build();
        Floor floor = Floor.builder().id(UUID.randomUUID()).building(building).floorNumber(1).build();
        PricePolicy policy = PricePolicy.builder().id(UUID.randomUUID()).name("Giá phòng 8 người")
                .roomType(RoomType.STANDARD_8).pricePerMonth(new BigDecimal("500000"))
                .effectiveFrom(start).isActive(true).build();
        Room room = Room.builder().id(UUID.randomUUID()).building(building).floor(floor).roomNumber("A101")
                .roomType(RoomType.STANDARD_8).capacity(8).genderType(GenderType.MALE)
                .status(RoomStatus.AVAILABLE).currentOccupancy(1).pricePolicy(policy).build();
        Bed bed = Bed.builder().id(UUID.randomUUID()).room(room).bedNumber("01").status(BedStatus.OCCUPIED).build();
        Registration registration = Registration.builder().id(UUID.randomUUID()).user(student)
                .requestedRoomType(RoomType.STANDARD_8).requestedGenderType(GenderType.MALE)
                .preferredStartDate(start).status(RegistrationStatus.APPROVED).build();
        RoomAssignment assignment = RoomAssignment.builder().id(UUID.randomUUID()).registration(registration)
                .user(student).bed(bed).startDate(start).endDate(LocalDate.of(2027, 12, 31))
                .status(AssignmentStatus.ACTIVE).assignedBy(staff).build();
        when(assignmentRepository.findDetailedById(assignment.getId())).thenReturn(Optional.of(assignment));
        when(contractRepository.findByAssignmentId(assignment.getId())).thenReturn(Optional.empty());
        when(contractRepository.existsByContractCode(anyString())).thenReturn(false);
        when(contractRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findByUsername("staff")).thenReturn(Optional.of(staff));
        when(profileRepository.findById(student.getId())).thenReturn(Optional.empty());

        ContractResponse created = service().create(new CreateContractRequest(assignment.getId(), start, firstEnd, new BigDecimal("500000")));
        Contract persisted = verifyAndCaptureContract();
        when(contractRepository.findById(persisted.getId())).thenReturn(Optional.of(persisted));
        when(contractRepository.existsByUserIdAndStatus(student.getId(), ContractStatus.ACTIVE)).thenReturn(false);

        ContractResponse activated = service().activate(persisted.getId());
        ContractResponse renewed = service().renew(persisted.getId(), new RenewContractRequest(renewedEnd));
        ContractResponse terminated = service().terminate(persisted.getId(), new TerminateContractRequest("Sinh viên trả phòng"));

        assertEquals(ContractStatus.DRAFT, created.status());
        assertEquals(ContractStatus.ACTIVE, activated.status());
        assertEquals(renewedEnd, renewed.endDate());
        assertEquals(ContractStatus.TERMINATED, terminated.status());
        assertEquals("Sinh viên trả phòng", terminated.terminationReason());
        assertEquals(AssignmentStatus.ENDED, assignment.getStatus());
        assertEquals(BedStatus.AVAILABLE, bed.getStatus());
        assertEquals(0, room.getCurrentOccupancy());
        verify(assignmentRepository).save(assignment);
        verify(bedRepository).save(bed);
        verify(roomRepository).save(room);
    }

    private Contract verifyAndCaptureContract() {
        var captor = org.mockito.ArgumentCaptor.forClass(Contract.class);
        verify(contractRepository).save(captor.capture());
        return captor.getValue();
    }

    private ContractServiceImpl service() {
        return new ContractServiceImpl(contractRepository, assignmentRepository, bedRepository, roomRepository,
                userRepository, profileRepository, auditLogService);
    }
}
