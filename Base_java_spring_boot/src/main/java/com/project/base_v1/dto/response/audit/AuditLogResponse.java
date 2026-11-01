package com.project.base_v1.dto.response.audit;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        UUID userId,
        String username,
        String email,
        String action,
        String entityType,
        UUID entityId,
        String ipAddress,
        String userAgent,
        Instant createdAt
) {
}
