package com.project.base_v1.dto.response.operation;
import java.time.Instant;
import java.util.UUID;
public record NotificationResponse(UUID id, String title, String content, String notificationType,
        UUID referenceId, boolean read, Instant readAt, String emailDeliveryStatus, Instant createdAt) {}
