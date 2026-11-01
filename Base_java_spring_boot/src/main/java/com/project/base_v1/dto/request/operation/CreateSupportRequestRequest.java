package com.project.base_v1.dto.request.operation;

import com.project.base_v1.enums.RequestPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateSupportRequestRequest(
        @NotBlank @Size(max = 40) String requestTypeCode,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 4000) String description,
        @NotNull RequestPriority priority
) {}
