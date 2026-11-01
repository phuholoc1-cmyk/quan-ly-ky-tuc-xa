package com.project.base_v1.dto.response.operation;

import java.time.Instant;
import java.util.UUID;

public record RequestAttachmentResponse(UUID id, String originalName, String contentType, long fileSize,
                                        String downloadUrl, Instant createdAt) {}
