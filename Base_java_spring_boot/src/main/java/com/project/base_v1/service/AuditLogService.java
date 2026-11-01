package com.project.base_v1.service;

import com.project.base_v1.dto.response.audit.AuditLogResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AuditLogService {
    default void log(UUID userId, String action) {
        log(userId, action, entityTypeFor(action), null, null, null);
    }

    void log(UUID userId, String action, String entityType, UUID entityId, String oldValue, String newValue);

    Page<AuditLogResponse> search(String keyword, String action, UUID userId,
                                  LocalDate from, LocalDate to, Pageable pageable);

    List<String> actions();

    byte[] exportCsv(String keyword, String action, UUID userId, LocalDate from, LocalDate to);

    private static String entityTypeFor(String action) {
        if (action == null) return null;
        if (action.contains("REGISTRATION")) return "REGISTRATION";
        if (action.contains("ASSIGNMENT")) return "ROOM_ASSIGNMENT";
        if (action.contains("CONTRACT")) return "CONTRACT";
        if (action.contains("METER") || action.contains("TARIFF") || action.contains("INVOICE")
                || action.contains("PAYMENT")) return "BILLING";
        if (action.contains("SUPPORT_REQUEST") || action.contains("REQUEST_ATTACHMENT")) return "SUPPORT_REQUEST";
        if (action.contains("TRANSFER")) return "TRANSFER_REQUEST";
        if (action.contains("RETURN")) return "RETURN_REQUEST";
        if (action.contains("VIOLATION")) return "VIOLATION";
        if (action.contains("NOTIFICATION")) return "NOTIFICATION";
        if (action.contains("STUDENT") || action.contains("REGISTRY")) return "STUDENT_REGISTRY";
        if (action.equals("LOGIN") || action.equals("LOGOUT") || action.equals("REGISTER")) return "USER";
        return "SYSTEM";
    }
}
