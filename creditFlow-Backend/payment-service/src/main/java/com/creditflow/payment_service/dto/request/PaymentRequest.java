package com.creditflow.payment_service.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PaymentRequest {

    @NotNull
    @Positive
    private Long customerId;

    @NotNull
    @DecimalMin(value = "0.01")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal amount;

    @NotNull
    private PaymentMethod paymentMethod;

    @Size(max = 1000)
    private String notes;

    private LocalDateTime paymentDate;

    @Valid
    private List<ManualAllocation> allocations;

    public enum PaymentMethod {
        CASH,
        UPI,
        BANK_TRANSFER,
        CHEQUE,
        OTHER
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ManualAllocation {

        @NotNull
        @Positive
        private Long invoiceId;

        @NotNull
        @DecimalMin(value = "0.01")
        @Digits(integer = 10, fraction = 2)
        private BigDecimal allocatedAmount;
    }
}
