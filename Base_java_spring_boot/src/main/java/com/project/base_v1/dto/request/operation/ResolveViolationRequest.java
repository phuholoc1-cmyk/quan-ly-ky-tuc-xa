package com.project.base_v1.dto.request.operation;
import jakarta.validation.constraints.*;
public record ResolveViolationRequest(@NotBlank @Size(max=4000) String resolutionNote) {}
