package com.project.base_v1.security;

import com.project.base_v1.controller.*;
import com.project.base_v1.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import com.project.base_v1.enums.ReportType;

@SpringJUnitConfig(PhaseFlowAuthorizationTest.Config.class)
class PhaseFlowAuthorizationTest {
    @jakarta.annotation.Resource RegistrationController registrations;
    @jakarta.annotation.Resource RoomAssignmentController assignments;
    @jakarta.annotation.Resource ContractController contracts;
    @jakarta.annotation.Resource BillingController billing;
    @jakarta.annotation.Resource SupportRequestController supportRequests;
    @jakarta.annotation.Resource TransferController transfers;
    @jakarta.annotation.Resource ReturnController returns;
    @jakarta.annotation.Resource ViolationController violations;
    @jakarta.annotation.Resource NotificationController notifications;
    @jakarta.annotation.Resource DashboardReportController dashboardReports;
    @jakarta.annotation.Resource AuditLogController auditLogs;

    @Test
    @WithMockUser(roles = "USER")
    void studentCannotUseStaffManagementOperations() {
        assertThrows(AccessDeniedException.class, () -> registrations.getQueue(null, null, null));
        assertThrows(AccessDeniedException.class, () -> assignments.assign(null));
        assertThrows(AccessDeniedException.class, () -> contracts.create(null));
        assertThrows(AccessDeniedException.class, () -> billing.previewInvoice(null));
        assertThrows(AccessDeniedException.class, () -> billing.directPayment(null));
        assertThrows(AccessDeniedException.class, () -> supportRequests.all(null, null, null, null));
        assertThrows(AccessDeniedException.class, () -> supportRequests.process(null, null));
        assertThrows(AccessDeniedException.class, () -> transfers.all(null, null));
        assertThrows(AccessDeniedException.class, () -> transfers.review(null, null));
        assertThrows(AccessDeniedException.class, () -> returns.all(null, null));
        assertThrows(AccessDeniedException.class, () -> returns.review(null, null));
        assertThrows(AccessDeniedException.class, () -> violations.create(null));
        assertThrows(AccessDeniedException.class, () -> violations.all(null, null));
        assertThrows(AccessDeniedException.class, () -> violations.resolve(null, null));
        assertThrows(AccessDeniedException.class, () -> dashboardReports.report(ReportType.RESIDENTS, null, null, null));
        assertThrows(AccessDeniedException.class, () -> auditLogs.search(null, null, null, null, null, null));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staffCannotUseStudentOwnershipEndpoints() {
        assertThrows(AccessDeniedException.class, registrations::getMyRegistrations);
        assertThrows(AccessDeniedException.class, assignments::mine);
        assertThrows(AccessDeniedException.class, contracts::mine);
        assertThrows(AccessDeniedException.class, billing::myInvoices);
        assertThrows(AccessDeniedException.class, billing::myPayments);
        assertThrows(AccessDeniedException.class, () -> supportRequests.create(null));
        assertThrows(AccessDeniedException.class, () -> transfers.create(null));
        assertThrows(AccessDeniedException.class, transfers::mine);
        assertThrows(AccessDeniedException.class, () -> returns.create(null));
        assertThrows(AccessDeniedException.class, returns::mine);
        assertThrows(AccessDeniedException.class, violations::mine);
        assertThrows(AccessDeniedException.class, () -> violations.appeal(null, null));
        assertDoesNotThrow(() -> dashboardReports.report(ReportType.RESIDENTS, null, null, null));
        assertThrows(AccessDeniedException.class, auditLogs::actions);
    }

    @Test
    @WithMockUser(roles = "USER")
    void studentCanReachOwnHistoryOperations() {
        assertDoesNotThrow(registrations::getMyRegistrations);
        assertDoesNotThrow(assignments::mine);
        assertDoesNotThrow(contracts::mine);
        assertDoesNotThrow(billing::myInvoices);
        assertDoesNotThrow(billing::myPayments);
        assertDoesNotThrow(supportRequests::mine);
        assertDoesNotThrow(transfers::mine);
        assertDoesNotThrow(returns::mine);
        assertDoesNotThrow(violations::mine);
        assertDoesNotThrow(notifications::mine);
        assertDoesNotThrow(notifications::unreadCount);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void onlyAdminCanReadAuditLog() {
        assertDoesNotThrow(auditLogs::actions);
    }

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean RegistrationService registrationService() { return mock(RegistrationService.class); }
        @Bean RoomAssignmentService roomAssignmentService() { return mock(RoomAssignmentService.class); }
        @Bean ContractService contractService() { return mock(ContractService.class); }
        @Bean BillingService billingService() { return mock(BillingService.class); }
        @Bean SupportRequestService supportRequestService() { return mock(SupportRequestService.class); }
        @Bean TransferService transferService() { return mock(TransferService.class); }
        @Bean ReturnService returnService() { return mock(ReturnService.class); }
        @Bean ViolationService violationService() { return mock(ViolationService.class); }
        @Bean NotificationService notificationService() { return mock(NotificationService.class); }
        @Bean DashboardReportService dashboardReportService() { return mock(DashboardReportService.class); }
        @Bean AuditLogService auditLogService() { return mock(AuditLogService.class); }
        @Bean RegistrationController registrationController(RegistrationService service) { return new RegistrationController(service); }
        @Bean RoomAssignmentController roomAssignmentController(RoomAssignmentService service) { return new RoomAssignmentController(service); }
        @Bean ContractController contractController(ContractService service) { return new ContractController(service); }
        @Bean BillingController billingController(BillingService service) { return new BillingController(service); }
        @Bean SupportRequestController supportRequestController(SupportRequestService service) { return new SupportRequestController(service); }
        @Bean TransferController transferController(TransferService service) { return new TransferController(service); }
        @Bean ReturnController returnController(ReturnService service) { return new ReturnController(service); }
        @Bean ViolationController violationController(ViolationService service) { return new ViolationController(service); }
        @Bean NotificationController notificationController(NotificationService service) { return new NotificationController(service); }
        @Bean DashboardReportController dashboardReportController(DashboardReportService service) { return new DashboardReportController(service); }
        @Bean AuditLogController auditLogController(AuditLogService service) { return new AuditLogController(service); }
    }
}
