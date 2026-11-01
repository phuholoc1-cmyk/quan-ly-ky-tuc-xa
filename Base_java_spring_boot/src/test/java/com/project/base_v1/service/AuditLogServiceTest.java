package com.project.base_v1.service;

import com.project.base_v1.entity.User;
import com.project.base_v1.enums.AccountStatus;
import com.project.base_v1.enums.AuditAction;
import com.project.base_v1.enums.UserRole;
import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.repository.UserRepository;
import com.project.base_v1.service.impl.AuditLogServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@Import(AuditLogServiceImpl.class)
class AuditLogServiceTest {

    @Autowired AuditLogService auditLogService;
    @Autowired UserRepository userRepository;
    @Autowired TestEntityManager entityManager;
    @MockitoBean AuditLogWebSocketService webSocketService;

    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void recordsMetadataAndSupportsAdminSearchAndCsvExport() {
        UUID userId = UUID.randomUUID();
        userRepository.saveAndFlush(User.builder()
                .id(userId)
                .username("quantri.audit")
                .email("audit@example.com")
                .password("encoded")
                .role(UserRole.ADMIN)
                .status(AccountStatus.ACTIVE)
                .build());

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "203.0.113.15, 10.0.0.1");
        request.addHeader("User-Agent", "Phase-8-Test-Agent");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        auditLogService.log(userId, AuditAction.LOGIN.name(), "USER", userId, null, "ACTIVE");
        entityManager.flush();
        entityManager.clear();

        var page = auditLogService.search("quantri", AuditAction.LOGIN.name(), userId,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(1), PageRequest.of(0, 20));

        assertEquals(1, page.getTotalElements());
        var item = page.getContent().getFirst();
        assertEquals("quantri.audit", item.username());
        assertEquals("203.0.113.15", item.ipAddress());
        assertEquals("Phase-8-Test-Agent", item.userAgent());
        assertEquals("USER", item.entityType());

        String csv = new String(auditLogService.exportCsv(null, AuditAction.LOGIN.name(), null,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(1)), StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("quantri.audit"));
        assertTrue(csv.contains("203.0.113.15"));
    }

    @Test
    void rejectsInvalidOrExcessiveDateRange() {
        assertThrows(BusinessException.class, () -> auditLogService.search(null, null, null,
                LocalDate.now(), LocalDate.now().minusDays(1), PageRequest.of(0, 20)));
        assertThrows(BusinessException.class, () -> auditLogService.exportCsv(null, null, null,
                LocalDate.of(2020, 1, 1), LocalDate.of(2026, 1, 2)));
    }
}
