package com.creditflow.payment_service.dto.response;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PaymentAllocationResponse {

    private Long invoiceId;
    private BigDecimal allocatedAmount;
    private BigDecimal totalPaid;
    private BigDecimal balanceAmount;
}
