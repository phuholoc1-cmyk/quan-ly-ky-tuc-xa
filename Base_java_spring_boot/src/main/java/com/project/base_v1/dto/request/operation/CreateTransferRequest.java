package com.project.base_v1.dto.request.operation;
import jakarta.validation.constraints.*;
import java.util.UUID;
public record CreateTransferRequest(UUID requestedRoomId, @NotBlank @Size(max=2000) String reason) {}
