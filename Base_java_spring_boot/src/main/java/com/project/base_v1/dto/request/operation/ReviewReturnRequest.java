package com.project.base_v1.dto.request.operation;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;
public record ReviewReturnRequest(boolean approved, @Size(max=4000) String inspectionNote,
                                  @DecimalMin("0") BigDecimal additionalCharge, UUID chargeInvoiceId,
                                  @Size(max=2000) String reviewNote) {}
