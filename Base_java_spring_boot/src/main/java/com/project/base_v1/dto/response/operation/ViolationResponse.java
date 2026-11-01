package com.project.base_v1.dto.response.operation;
import com.project.base_v1.enums.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public record ViolationResponse(UUID id, String violationCode, UUID userId, String studentCode, String studentName,
        ViolationType violationType, String description, String evidenceUrl, BigDecimal fineAmount,
        UUID invoiceId, String invoiceCode, Instant occurredAt, String recordedByName, ViolationStatus status,
        String appealReason, String resolutionNote, String resolvedByName, Instant resolvedAt, Instant createdAt) {}
