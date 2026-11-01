package com.project.base_v1.dto.response.operation;
import com.project.base_v1.enums.TransferStatus;
import java.time.Instant;
import java.util.UUID;
public record TransferResponse(UUID id, String requestCode, UUID userId, String studentCode, String studentName,
        UUID fromAssignmentId, String fromRoomNumber, UUID requestedRoomId, String requestedRoomNumber,
        UUID targetBedId, String targetRoomNumber, String targetBedNumber, UUID newAssignmentId,
        String reason, TransferStatus status, String reviewNote, String reviewedByName, Instant reviewedAt, Instant createdAt) {}
