package com.project.base_v1.dto.request.operation;
import jakarta.validation.constraints.*;
import java.util.UUID;
public record ReviewTransferRequest(boolean approved, UUID targetBedId, @Size(max=2000) String reviewNote) {}
