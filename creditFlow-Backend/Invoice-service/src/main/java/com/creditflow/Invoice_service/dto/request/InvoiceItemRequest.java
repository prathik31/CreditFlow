package com.creditflow.Invoice_service.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter 
@Setter
@NoArgsConstructor 
@AllArgsConstructor 
@Builder 
public class InvoiceItemRequest {

    @NotBlank(message = "Product code is required")
    @Size(max = 30, message = "Product code must not exceed 30 characters")
    private String productCode;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.000000001", message = "Quantity must be greater than zero")
    @Digits(integer = 9, fraction = 3, message = "Quantity must have at most 9 integer digits and 3 decimal places")
    private BigDecimal quantity;
}
