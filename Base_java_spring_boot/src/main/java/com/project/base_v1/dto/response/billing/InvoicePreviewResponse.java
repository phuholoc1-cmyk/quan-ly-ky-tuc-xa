package com.project.base_v1.dto.response.billing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record InvoicePreviewResponse(
        UUID contractId, String contractCode, String studentCode, String studentName,
        String roomNumber, LocalDate billingPeriod, LocalDate dueDate,
        BigDecimal subtotal, BigDecimal discount, BigDecimal fineAmount, BigDecimal totalAmount,
        List<InvoiceItemResponse> items
) {}
