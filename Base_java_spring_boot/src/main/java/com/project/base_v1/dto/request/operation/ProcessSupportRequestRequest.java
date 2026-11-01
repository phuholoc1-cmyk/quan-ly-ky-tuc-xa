package com.project.base_v1.dto.request.operation;

import com.project.base_v1.enums.RequestStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProcessSupportRequestRequest(
        @NotNull RequestStatus status,
        @Size(max = 4000) String resolutionNote
) {}
