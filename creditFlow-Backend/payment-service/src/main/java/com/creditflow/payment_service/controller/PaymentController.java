package com.creditflow.payment_service.controller;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.creditflow.payment_service.dto.request.PaymentRequest;
import com.creditflow.payment_service.dto.response.PaymentResponse;
import com.creditflow.payment_service.service.PaymentService;

@RestController
@RequestMapping("/api/payments")
@Validated
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> recordPayment(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.recordPayment(request));
    }

    @GetMapping
    public List<PaymentResponse> getAllPayments() {
        return paymentService.getAllPayments();
    }

    @GetMapping("/{id}")
    public PaymentResponse getPaymentById(@PathVariable @Positive Long id) {
        return paymentService.getPaymentById(id);
    }

    @GetMapping("/customer/{customerId}")
    public List<PaymentResponse> getPaymentsByCustomer(
            @PathVariable @Positive Long customerId) {
        return paymentService.getPaymentsByCustomerId(customerId);
    }

    @GetMapping("/reference/{reference}")
    public PaymentResponse getPaymentByReference(@PathVariable String reference) {
        return paymentService.getPaymentByReference(reference);
    }

    @GetMapping("/invoice/{invoiceId}")
    public List<PaymentResponse> getPaymentsByInvoice(
            @PathVariable @Positive Long invoiceId) {
        return paymentService.getPaymentsByInvoiceId(invoiceId);
    }
}
