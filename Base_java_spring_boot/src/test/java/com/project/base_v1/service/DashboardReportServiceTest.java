package com.project.base_v1.service;

import com.project.base_v1.dto.response.dashboard.DashboardResponse;
import com.project.base_v1.entity.*;
import com.project.base_v1.enums.*;
import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.exception.ErrorCode;
import com.project.base_v1.repository.*;
import com.project.base_v1.service.impl.DashboardReportServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@Import(DashboardReportServiceImpl.class)
class DashboardReportServiceTest {
    @Autowired DashboardReportService service;
    @Autowired TestEntityManager entityManager;
    @Autowired UserRepository users;
    @Autowired UserProfileRepository profiles;
    @Autowired BuildingRepository buildings;
    @Autowired FloorRepository floors;
    @Autowired RoomRepository rooms;
    @Autowired BedRepository beds;
    @Autowired RegistrationRepository registrations;
    @Autowired RoomAssignmentRepository assignments;
    @Autowired ContractRepository contracts;
    @Autowired InvoiceRepository invoices;
    @Autowired RequestTypeRepository requestTypes;
    @Autowired SupportRequestRepository requests;
    @Autowired ViolationRepository violations;
    @Autowired AuditLogRepository audits;

    @Test
    void dashboardCalculatesKpisFromSourceData() {
        Fixture fixture = fixture();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Bangkok"));

        DashboardResponse response = service.dashboard(today.minusMonths(1), today, fixture.buildingId(), true);

        assertEquals(1, response.staff().activeResidents());
        assertEquals(1, response.staff().totalRooms());
        assertEquals(2, response.staff().totalBeds());
        assertEquals(1, response.staff().availableBeds());
        assertEquals(0, response.staff().occupancyRate().compareTo(new BigDecimal("50.0")));
        assertEquals(1, response.staff().pendingRegistrations());
        assertEquals(1, response.staff().unpaidInvoices());
        assertEquals(1, response.staff().overdueInvoices());
        assertEquals(0, response.staff().outstandingDebt().compareTo(new BigDecimal("800.00")));
        assertEquals(1, response.staff().openIncidents());
        assertEquals(1, response.staff().violationCount());
        assertNotNull(response.admin());
        assertEquals(4, response.admin().totalAccounts());
        assertEquals(1, response.admin().auditEvents());
        assertEquals(1, response.buildings().size());
        assertEquals(1, response.monthlyFinance().size());
    }

    @Test
    void reportAndCsvUseVietnameseHeadersAndFilteredRows() {
        Fixture fixture = fixture();
        LocalDate today = LocalDate.now();

        var report = service.report(ReportType.RESIDENTS, today.minusMonths(1), today, fixture.buildingId());
        String csv = new String(service.exportCsv(ReportType.RESIDENTS, today.minusMonths(1), today, fixture.buildingId()));

        assertEquals(1, report.totalRows());
        assertEquals("SV001", report.rows().getFirst().get("student_code"));
        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("Mã sinh viên"));
        assertTrue(csv.contains("SV001"));
    }

    @Test
    void dashboardRejectsInvalidRange() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.dashboard(LocalDate.now(), LocalDate.now().minusDays(1), null, false));
        assertEquals(ErrorCode.INVALID_REPORT_RANGE, error.getErrorCode());
    }

    @Test
    void everyReportTypeRunsAgainstSourceTables() {
        Fixture fixture = fixture();
        LocalDate today = LocalDate.now();

        assertEquals(1, service.report(ReportType.RESIDENTS, today.minusMonths(1), today.plusYears(1), fixture.buildingId()).totalRows());
        assertEquals(1, service.report(ReportType.CONTRACTS, today.minusMonths(1), today.plusYears(1), fixture.buildingId()).totalRows());
        assertEquals(1, service.report(ReportType.FINANCE, today.minusMonths(1), today.plusYears(1), fixture.buildingId()).totalRows());
        assertEquals(2, service.report(ReportType.OPERATIONS, today.minusMonths(1), today.plusYears(1), fixture.buildingId()).totalRows());
    }

    private Fixture fixture() {
        User admin = users.save(user("admin-report", "admin-report@ktx.test", UserRole.ADMIN));
        User staff = users.save(user("staff-report", "staff-report@ktx.test", UserRole.STAFF));
        User student = users.save(user("student-report", "student-report@ktx.test", UserRole.USER));
        User waiting = users.save(user("waiting-report", "waiting-report@ktx.test", UserRole.USER));
        profiles.save(UserProfile.builder().userId(student.getId()).studentCode("SV001").fullName("Nguyễn Văn Báo Cáo").build());
        profiles.save(UserProfile.builder().userId(waiting.getId()).studentCode("SV002").fullName("Trần Thị Chờ").build());

        Building building = buildings.save(Building.builder().id(UUID.randomUUID()).code("RPT").name("Tòa báo cáo")
                .genderType(GenderType.MIXED).totalFloors(1).status(FacilityStatus.ACTIVE).build());
        Floor floor = floors.save(Floor.builder().id(UUID.randomUUID()).building(building).floorNumber(1).status(FacilityStatus.ACTIVE).build());
        Room room = rooms.save(Room.builder().id(UUID.randomUUID()).building(building).floor(floor).roomNumber("101")
                .roomType(RoomType.STANDARD_8).capacity(2).currentOccupancy(1).genderType(GenderType.MIXED).status(RoomStatus.AVAILABLE).build());
        Bed occupied = beds.save(Bed.builder().id(UUID.randomUUID()).room(room).bedNumber("01").status(BedStatus.OCCUPIED).build());
        beds.save(Bed.builder().id(UUID.randomUUID()).room(room).bedNumber("02").status(BedStatus.AVAILABLE).build());

        LocalDate today = LocalDate.now();
        Registration approved = registrations.save(Registration.builder().id(UUID.randomUUID()).user(student)
                .requestedRoomType(RoomType.STANDARD_8).requestedGenderType(GenderType.MIXED)
                .preferredStartDate(today.minusDays(10)).status(RegistrationStatus.APPROVED).build());
        registrations.save(Registration.builder().id(UUID.randomUUID()).user(waiting)
                .requestedRoomType(RoomType.STANDARD_8).requestedGenderType(GenderType.MIXED)
                .preferredStartDate(today.plusDays(1)).status(RegistrationStatus.PENDING).build());
        RoomAssignment assignment = assignments.save(RoomAssignment.builder().id(UUID.randomUUID()).registration(approved)
                .user(student).bed(occupied).startDate(today.minusDays(10)).status(AssignmentStatus.ACTIVE).assignedBy(staff).build());
        Contract contract = contracts.save(Contract.builder().id(UUID.randomUUID()).contractCode("KTX-RPT")
                .user(student).assignment(assignment).startDate(today.minusDays(10)).endDate(today.plusMonths(6))
                .rentalPrice(new BigDecimal("1000")).deposit(BigDecimal.ZERO).status(ContractStatus.ACTIVE).build());
        invoices.save(Invoice.builder().id(UUID.randomUUID()).invoiceCode("HD-RPT").user(student).contract(contract)
                .billingPeriod(today.withDayOfMonth(1)).dueDate(today.minusDays(1)).subtotal(new BigDecimal("1000"))
                .discount(BigDecimal.ZERO).fineAmount(BigDecimal.ZERO).totalAmount(new BigDecimal("1000"))
                .paidAmount(new BigDecimal("200")).status(InvoiceStatus.PARTIALLY_PAID).issuedAt(Instant.now()).build());
        RequestType requestType = requestTypes.save(RequestType.builder().id(UUID.randomUUID()).code("RPT")
                .name("Yêu cầu báo cáo").active(true).build());
        SupportRequest supportRequest = SupportRequest.builder().id(UUID.randomUUID()).requestCode("YC-RPT").user(student)
                .requestType(requestType).title("Sự cố mẫu").description("Dùng kiểm tra KPI")
                .priority(RequestPriority.NORMAL).status(RequestStatus.PROCESSING).build();
        supportRequest.setCreatedAt(Instant.now());
        requests.save(supportRequest);
        Violation violation = Violation.builder().id(UUID.randomUUID()).violationCode("VP-RPT").user(student)
                .violationType(ViolationType.NOISE).description("Gây tiếng ồn").fineAmount(BigDecimal.ZERO)
                .occurredAt(Instant.now()).recordedBy(staff).status(ViolationStatus.RECORDED).build();
        violation.setCreatedAt(Instant.now());
        violations.save(violation);
        audits.save(AuditLog.builder().id(UUID.randomUUID()).userId(admin.getId()).action("VIEW_REPORT").createdAt(Instant.now()).build());
        entityManager.flush();
        return new Fixture(building.getId());
    }

    private User user(String username, String email, UserRole role) {
        return User.builder().id(UUID.randomUUID()).username(username).email(email).password("encoded")
                .role(role).status(AccountStatus.ACTIVE).build();
    }

    private record Fixture(UUID buildingId) {}
}
