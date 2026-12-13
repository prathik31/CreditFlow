package com.creditflow.Invoice_service.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class InvoiceCreateRequest {

    @NotEmpty(message = "An invoice must contain at least one item")
    private List<@Valid InvoiceItemRequest> items;
}
