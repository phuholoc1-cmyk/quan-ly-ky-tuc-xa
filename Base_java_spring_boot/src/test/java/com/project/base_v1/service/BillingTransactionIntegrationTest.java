package com.project.base_v1.service;

import com.project.base_v1.config.VnPayProperties;
import com.project.base_v1.dto.request.billing.CreatePaymentRequest;
import com.project.base_v1.dto.response.billing.PaymentResponse;
import com.project.base_v1.entity.*;
import com.project.base_v1.enums.*;
import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.exception.ErrorCode;
import com.project.base_v1.repository.*;
import com.project.base_v1.service.impl.BillingServiceImpl;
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
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DataJpaTest
@ActiveProfiles("test")
@Import(BillingServiceImpl.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class BillingTransactionIntegrationTest {
    @Autowired BillingService service;
    @Autowired UserRepository userRepository;
    @Autowired BuildingRepository buildingRepository;
    @Autowired FloorRepository floorRepository;
    @Autowired RoomRepository roomRepository;
    @Autowired BedRepository bedRepository;
    @Autowired RegistrationRepository registrationRepository;
    @Autowired RoomAssignmentRepository assignmentRepository;
    @Autowired ContractRepository contractRepository;
    @Autowired InvoiceRepository invoiceRepository;
    @Autowired PaymentRepository paymentRepository;
    @Autowired UtilityMeterRepository meterRepository;
    @Autowired MeterReadingRepository readingRepository;
    @Autowired UtilityTariffRepository tariffRepository;
    @Autowired UserProfileRepository profileRepository;
    @MockitoBean AuditLogService auditLogService;
    @MockitoBean VnPayProperties vnPayProperties;

    @BeforeEach
    void cleanDatabase() {
        paymentRepository.deleteAll();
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
        reset(auditLogService, vnPayProperties);
    }

    @Test
    void concurrentFullPayments_onlyOneCanSettleInvoice() throws Exception {
        Fixture fixture = fixture("PAY-RACE", new BigDecimal("100000"));
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Boolean> first = executor.submit(paymentTask(fixture, "race-a", ready, start));
            Future<Boolean> second = executor.submit(paymentTask(fixture, "race-b", ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            int successes = (first.get(10, TimeUnit.SECONDS) ? 1 : 0) + (second.get(10, TimeUnit.SECONDS) ? 1 : 0);

            assertEquals(1, successes);
            assertEquals(1, paymentRepository.count());
            Invoice invoice = invoiceRepository.findById(fixture.invoiceId()).orElseThrow();
            assertEquals(InvoiceStatus.PAID, invoice.getStatus());
            assertEquals(0, invoice.getPaidAmount().compareTo(new BigDecimal("100000.00")));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentSameIdempotencyKey_returnsOnePaymentWithoutDoubleCharge() throws Exception {
        Fixture fixture = fixture("IDEMPOTENT", new BigDecimal("100000"));
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<UUID> task = () -> {
                authenticate(fixture.staffUsername());
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                return service.recordCashPayment(new CreatePaymentRequest(
                        fixture.invoiceId(), new BigDecimal("100000"), "same-key")).id();
            };
            Future<UUID> first = executor.submit(task);
            Future<UUID> second = executor.submit(task);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            assertEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(1, paymentRepository.count());
            assertEquals(0, invoiceRepository.findById(fixture.invoiceId()).orElseThrow().getPaidAmount()
                    .compareTo(new BigDecimal("100000.00")));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void paymentFailure_rollsBackPaymentAndInvoiceBalance() {
        Fixture fixture = fixture("PAY-ROLLBACK", new BigDecimal("100000"));
        authenticate(fixture.staffUsername());
        doThrow(new IllegalStateException("audit unavailable")).when(auditLogService).log(any(), any());

        assertThrows(IllegalStateException.class, () -> service.recordCashPayment(new CreatePaymentRequest(
                fixture.invoiceId(), new BigDecimal("50000"), "rollback-key")));

        assertEquals(0, paymentRepository.count());
        Invoice invoice = invoiceRepository.findById(fixture.invoiceId()).orElseThrow();
        assertEquals(InvoiceStatus.ISSUED, invoice.getStatus());
        assertEquals(0, invoice.getPaidAmount().compareTo(new BigDecimal("0.00")));
    }

    @Test
    void studentCannotReadOrPayAnotherStudentsInvoice() {
        Fixture fixture = fixture("OWNERSHIP", new BigDecimal("100000"));
        User otherStudent = userRepository.save(User.builder().id(UUID.randomUUID()).username("other-student")
                .email("other-student@ktx.test").password("encoded").role(UserRole.USER).build());
        authenticate(otherStudent.getUsername());
        when(vnPayProperties.getTmnCode()).thenReturn("TESTCODE");
        when(vnPayProperties.getSecretKey()).thenReturn("TESTSECRET");

        BusinessException readError = assertThrows(BusinessException.class, () -> service.getInvoice(fixture.invoiceId()));
        BusinessException payError = assertThrows(BusinessException.class, () -> service.createVnPayPayment(
                new CreatePaymentRequest(fixture.invoiceId(), new BigDecimal("100000"), "foreign-key"), "127.0.0.1"));

        assertEquals(ErrorCode.ACCESS_DENIED, readError.getErrorCode());
        assertEquals(ErrorCode.ACCESS_DENIED, payError.getErrorCode());
        assertEquals(0, paymentRepository.count());
    }

    private Callable<Boolean> paymentTask(Fixture fixture, String key, CountDownLatch ready, CountDownLatch start) {
        return () -> {
            authenticate(fixture.staffUsername());
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
                service.recordCashPayment(new CreatePaymentRequest(fixture.invoiceId(), new BigDecimal("100000"), key));
                return true;
            } catch (BusinessException exception) {
                assertTrue(exception.getErrorCode() == ErrorCode.INVOICE_IMMUTABLE
                        || exception.getErrorCode() == ErrorCode.PAYMENT_OVERPAYMENT);
                return false;
            } finally {
                SecurityContextHolder.clearContext();
            }
        };
    }

    private Fixture fixture(String suffix, BigDecimal total) {
        User staff = userRepository.save(User.builder().id(UUID.randomUUID()).username("staff-" + suffix)
                .email("staff-" + suffix + "@ktx.test").password("encoded").role(UserRole.STAFF).build());
        User student = userRepository.save(User.builder().id(UUID.randomUUID()).username("student-" + suffix)
                .email("student-" + suffix + "@ktx.test").password("encoded").role(UserRole.USER).build());
        Building building = buildingRepository.save(Building.builder().id(UUID.randomUUID()).code("B-" + suffix)
                .name("Tòa " + suffix).genderType(GenderType.MALE).totalFloors(1).build());
        Floor floor = floorRepository.save(Floor.builder().id(UUID.randomUUID()).building(building).floorNumber(1).build());
        Room room = roomRepository.save(Room.builder().id(UUID.randomUUID()).floor(floor).building(building)
                .roomNumber("101-" + suffix).roomType(RoomType.STANDARD_8).capacity(8)
                .genderType(GenderType.MALE).status(RoomStatus.AVAILABLE).currentOccupancy(1).build());
        Bed bed = bedRepository.save(Bed.builder().id(UUID.randomUUID()).room(room).bedNumber("01").status(BedStatus.OCCUPIED).build());
        Registration registration = registrationRepository.save(Registration.builder().id(UUID.randomUUID()).user(student)
                .requestedRoomType(RoomType.STANDARD_8).requestedGenderType(GenderType.MALE)
                .preferredStartDate(LocalDate.of(2026, 10, 1)).status(RegistrationStatus.APPROVED).build());
        RoomAssignment assignment = assignmentRepository.save(RoomAssignment.builder().id(UUID.randomUUID())
                .registration(registration).user(student).bed(bed).startDate(LocalDate.of(2026, 10, 1))
                .status(AssignmentStatus.ACTIVE).assignedBy(staff).build());
        Contract contract = contractRepository.save(Contract.builder().id(UUID.randomUUID()).contractCode("KTX-" + suffix)
                .user(student).assignment(assignment).startDate(LocalDate.of(2026, 10, 1))
                .endDate(LocalDate.of(2027, 6, 30)).rentalPrice(total).deposit(BigDecimal.ZERO)
                .status(ContractStatus.ACTIVE).build());
        Invoice invoice = invoiceRepository.save(Invoice.builder().id(UUID.randomUUID()).invoiceCode("HD-" + suffix)
                .user(student).contract(contract).billingPeriod(LocalDate.of(2026, 10, 1))
                .dueDate(LocalDate.of(2026, 10, 10)).subtotal(total).discount(BigDecimal.ZERO)
                .fineAmount(BigDecimal.ZERO).totalAmount(total).paidAmount(BigDecimal.ZERO)
                .status(InvoiceStatus.ISSUED).issuedAt(Instant.now()).build());
        return new Fixture(invoice.getId(), staff.getUsername());
    }

    private void authenticate(String username) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(username, null));
    }

    private record Fixture(UUID invoiceId, String staffUsername) {}
}
