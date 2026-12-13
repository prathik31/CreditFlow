package com.creditflow.remainder_service.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OverdueInvoiceResponse(
        Long id,
        String invoiceNumber,
        Long customerId,
        LocalDateTime invoiceDate,
        LocalDateTime dueDate,
        BigDecimal totalAmount,
        BigDecimal amountPaid,
        BigDecimal outstandingBalance,
        String status) {
}
