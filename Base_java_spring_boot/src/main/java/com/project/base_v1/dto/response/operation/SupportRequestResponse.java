package com.project.base_v1.dto.response.operation;

import com.project.base_v1.enums.RequestPriority;
import com.project.base_v1.enums.RequestStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SupportRequestResponse(
        UUID id, String requestCode, UUID userId, String studentCode, String studentName,
        String requestTypeCode, String requestTypeName, String title, String description,
        RequestPriority priority, RequestStatus status, UUID assignedToId, String assignedToName,
        String resolutionNote, Instant assignedAt, Instant resolvedAt, Instant createdAt,
        List<RequestAttachmentResponse> attachments
) {}
