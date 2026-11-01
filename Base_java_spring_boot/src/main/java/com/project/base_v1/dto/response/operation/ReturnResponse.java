package com.project.base_v1.dto.response.operation;
import com.project.base_v1.enums.ReturnStatus;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
public record ReturnResponse(UUID id, String requestCode, UUID userId, String studentCode, String studentName,
        UUID assignmentId, String roomNumber, UUID contractId, String contractCode, LocalDate requestedReturnDate,
        String reason, ReturnStatus status, String inspectionNote, BigDecimal additionalCharge,
        UUID chargeInvoiceId, BigDecimal outstandingDebt, String reviewNote, String reviewedByName,
        Instant reviewedAt, Instant completedAt, Instant createdAt) {}
