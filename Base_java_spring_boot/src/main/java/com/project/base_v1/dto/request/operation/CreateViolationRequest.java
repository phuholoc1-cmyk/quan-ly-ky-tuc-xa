package com.project.base_v1.dto.request.operation;
import com.project.base_v1.enums.ViolationType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public record CreateViolationRequest(@NotNull UUID userId, @NotNull ViolationType violationType,
        @NotBlank @Size(max=4000) String description, @Size(max=1000) String evidenceUrl,
        @NotNull @DecimalMin("0") BigDecimal fineAmount, @NotNull Instant occurredAt, UUID invoiceId) {}
