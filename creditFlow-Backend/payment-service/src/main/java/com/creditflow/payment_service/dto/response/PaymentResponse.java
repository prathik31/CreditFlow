package com.creditflow.payment_service.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PaymentResponse {

    private Long id;
    private String paymentReference;
    private Long customerId;
    private LocalDateTime paymentDate;
    private BigDecimal amount;
    private String paymentMethod;
    private String notes;
    private Long recordedBy;
    private LocalDateTime createdAt;
    private List<PaymentAllocationResponse> allocations;
}
