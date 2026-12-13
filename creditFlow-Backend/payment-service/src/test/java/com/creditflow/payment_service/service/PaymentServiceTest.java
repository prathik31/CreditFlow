package com.creditflow.payment_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.creditflow.payment_service.dto.request.PaymentRequest;
import com.creditflow.payment_service.entity.Invoice;
import com.creditflow.payment_service.entity.Payment;
import com.creditflow.payment_service.exception.ConflictException;
import com.creditflow.payment_service.repository.InvoiceRepository;
import com.creditflow.payment_service.repository.PaymentAllocationRepository;
import com.creditflow.payment_service.repository.PaymentRepository;
import com.creditflow.payment_service.security.JwtAuthenticationFilter.AuthenticatedUser;

class PaymentServiceTest {

    private PaymentRepository paymentRepository;
    private PaymentAllocationRepository allocationRepository;
    private InvoiceRepository invoiceRepository;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentRepository = mock(PaymentRepository.class);
        allocationRepository = mock(PaymentAllocationRepository.class);
        invoiceRepository = mock(InvoiceRepository.class);
        paymentService = new PaymentService(
                paymentRepository, allocationRepository, invoiceRepository);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new AuthenticatedUser(9L, "admin"),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void allocatesAutomaticallyFromOldestInvoiceFirst() {
        Invoice oldest = invoice(10L, "2026-01-01T10:00:00", "100.00");
        Invoice newest = invoice(11L, "2026-01-02T10:00:00", "100.00");
        when(paymentRepository.countCustomerById(3L)).thenReturn(1L);
        when(invoiceRepository.findByCustomerIdForUpdate(3L)).thenReturn(List.of(oldest, newest));
        when(allocationRepository.sumAllocatedAmountForInvoice(10L))
                .thenReturn(new BigDecimal("0.00"), new BigDecimal("100.00"));
        when(allocationRepository.sumAllocatedAmountForInvoice(11L))
                .thenReturn(new BigDecimal("0.00"), new BigDecimal("50.00"));
        when(invoiceRepository.findById(10L)).thenReturn(Optional.of(oldest));
        when(invoiceRepository.findById(11L)).thenReturn(Optional.of(newest));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(20L);
            return payment;
        });

        PaymentRequest request = new PaymentRequest();
        request.setCustomerId(3L);
        request.setAmount(new BigDecimal("150.00"));
        request.setPaymentMethod(PaymentRequest.PaymentMethod.CASH);

        var response = paymentService.recordPayment(request);

        assertEquals(2, response.getAllocations().size());
        assertEquals(10L, response.getAllocations().get(0).getInvoiceId());
        assertEquals(new BigDecimal("100.00"), response.getAllocations().get(0).getAllocatedAmount());
        assertEquals(11L, response.getAllocations().get(1).getInvoiceId());
        assertEquals(new BigDecimal("50.00"), response.getAllocations().get(1).getAllocatedAmount());
        assertEquals(new BigDecimal("100.00"), response.getAllocations().get(0).getTotalPaid());
        assertEquals(new BigDecimal("0.00"), response.getAllocations().get(0).getBalanceAmount());
        assertEquals(new BigDecimal("50.00"), response.getAllocations().get(1).getTotalPaid());
        assertEquals(new BigDecimal("50.00"), response.getAllocations().get(1).getBalanceAmount());
        assertEquals("PAID", oldest.getStatus());
        assertEquals("PARTIALLY_PAID", newest.getStatus());
        assertEquals(9L, response.getRecordedBy());
    }

    @Test
    void rejectsPaymentGreaterThanCustomerOutstandingBalance() {
        Invoice invoice = invoice(10L, "2026-01-01T10:00:00", "50.00");
        when(paymentRepository.countCustomerById(3L)).thenReturn(1L);
        when(invoiceRepository.findByCustomerIdForUpdate(3L)).thenReturn(List.of(invoice));
        when(allocationRepository.sumAllocatedAmountForInvoice(10L)).thenReturn(new BigDecimal("0.00"));

        PaymentRequest request = new PaymentRequest();
        request.setCustomerId(3L);
        request.setAmount(new BigDecimal("50.01"));
        request.setPaymentMethod(PaymentRequest.PaymentMethod.UPI);

        assertThrows(ConflictException.class, () -> paymentService.recordPayment(request));
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    private Invoice invoice(Long id, String invoiceDate, String total) {
        Invoice invoice = new Invoice();
        invoice.setId(id);
        invoice.setCustomerId(3L);
        invoice.setInvoiceDate(LocalDateTime.parse(invoiceDate));
        invoice.setTotalAmount(new BigDecimal(total));
        invoice.setStatus("UNPAID");
        return invoice;
    }
}
