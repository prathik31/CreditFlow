package com.creditflow.payment_service.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.creditflow.payment_service.dto.request.PaymentRequest;
import com.creditflow.payment_service.dto.response.PaymentAllocationResponse;
import com.creditflow.payment_service.dto.response.PaymentResponse;
import com.creditflow.payment_service.entity.Invoice;
import com.creditflow.payment_service.entity.Payment;
import com.creditflow.payment_service.entity.PaymentAllocation;
import com.creditflow.payment_service.exception.ConflictException;
import com.creditflow.payment_service.exception.ResourceNotFoundException;
import com.creditflow.payment_service.repository.InvoiceRepository;
import com.creditflow.payment_service.repository.PaymentAllocationRepository;
import com.creditflow.payment_service.repository.PaymentRepository;
import com.creditflow.payment_service.security.JwtAuthenticationFilter.AuthenticatedUser;

@Service
public class PaymentService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final PaymentRepository paymentRepository;
    private final PaymentAllocationRepository allocationRepository;
    private final InvoiceRepository invoiceRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentAllocationRepository allocationRepository,
            InvoiceRepository invoiceRepository) {
        this.paymentRepository = paymentRepository;
        this.allocationRepository = allocationRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request) {
        Long customerId = request.getCustomerId();
        if (paymentRepository.countCustomerById(customerId) == 0) {
            throw new ResourceNotFoundException("Customer not found with id: " + customerId);
        }

        List<Invoice> customerInvoices = invoiceRepository.findByCustomerIdForUpdate(customerId);
        Map<Long, BigDecimal> outstandingByInvoice = new HashMap<>();
        BigDecimal totalOutstanding = ZERO;
        for (Invoice invoice : customerInvoices) {
            if (isOpen(invoice)) {
                BigDecimal allocated = allocationRepository.sumAllocatedAmountForInvoice(invoice.getId());
                BigDecimal outstanding = invoice.getTotalAmount().subtract(allocated).max(ZERO);
                outstandingByInvoice.put(invoice.getId(), outstanding);
                totalOutstanding = totalOutstanding.add(outstanding);
            }
        }

        if (request.getAmount().compareTo(totalOutstanding) > 0) {
            throw new ConflictException("Payment exceeds the customer's total outstanding balance");
        }

        List<PaymentRequest.ManualAllocation> allocations = request.getAllocations() == null
                ? List.of()
                : request.getAllocations();
        List<PaymentAllocation> newAllocations = allocations.isEmpty()
                ? allocateAutomatically(customerInvoices, outstandingByInvoice, request.getAmount())
                : validateManualAllocations(
                        customerInvoices, outstandingByInvoice, allocations, request.getAmount());

        LocalDateTime now = LocalDateTime.now();
        Payment payment = new Payment();
        payment.setPaymentReference("PAY-" + UUID.randomUUID());
        payment.setCustomerId(customerId);
        payment.setPaymentDate(request.getPaymentDate() == null ? now : request.getPaymentDate());
        payment.setAmount(request.getAmount());
        payment.setPaymentMethod(request.getPaymentMethod().name());
        payment.setNotes(request.getNotes());
        payment.setRecordedBy(getAuthenticatedUserId());
        payment.setCreatedAt(now);
        payment = paymentRepository.save(payment);

        Map<Long, BigDecimal> allocatedByInvoice = new HashMap<>();
        for (PaymentAllocation allocation : newAllocations) {
            allocation.setPaymentId(payment.getId());
            allocation.setCreatedAt(now);
            allocatedByInvoice.merge(
                    allocation.getInvoiceId(), allocation.getAllocatedAmount(), BigDecimal::add);
        }
        allocationRepository.saveAll(newAllocations);

        for (Invoice invoice : customerInvoices) {
            BigDecimal allocated = allocatedByInvoice.get(invoice.getId());
            if (allocated == null || !isOpen(invoice)) {
                continue;
            }
            BigDecimal remaining = outstandingByInvoice.get(invoice.getId()).subtract(allocated);
            invoice.setStatus(remaining.compareTo(ZERO) == 0 ? "PAID" : "PARTIALLY_PAID");
            invoice.setUpdatedAt(now);
        }

        return toResponse(payment, newAllocations);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {
        return toResponses(paymentRepository.findAllByOrderByPaymentDateDescIdDesc());
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByCustomerId(Long customerId) {
        if (paymentRepository.countCustomerById(customerId) == 0) {
            throw new ResourceNotFoundException("Customer not found with id: " + customerId);
        }
        return toResponses(paymentRepository.findByCustomerIdOrderByPaymentDateDescIdDesc(customerId));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByReference(String reference) {
        Payment payment = paymentRepository.findByPaymentReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found with reference: " + reference));
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByInvoiceId(Long invoiceId) {
        if (!invoiceRepository.existsById(invoiceId)) {
            throw new ResourceNotFoundException("Invoice not found with id: " + invoiceId);
        }
        return toResponses(paymentRepository.findByInvoiceId(invoiceId));
    }

    private List<PaymentAllocation> allocateAutomatically(
            List<Invoice> invoices,
            Map<Long, BigDecimal> outstandingByInvoice,
            BigDecimal paymentAmount) {
        List<PaymentAllocation> allocations = new ArrayList<>();
        BigDecimal remaining = paymentAmount;
        for (Invoice invoice : invoices) {
            BigDecimal outstanding = outstandingByInvoice.get(invoice.getId());
            if (outstanding == null || outstanding.compareTo(ZERO) <= 0) {
                continue;
            }
            BigDecimal amount = remaining.min(outstanding);
            allocations.add(createAllocation(invoice.getId(), amount));
            remaining = remaining.subtract(amount);
            if (remaining.compareTo(ZERO) == 0) {
                break;
            }
        }
        if (remaining.compareTo(ZERO) > 0) {
            throw new ConflictException("Payment could not be fully allocated");
        }
        return allocations;
    }

    private List<PaymentAllocation> validateManualAllocations(
            List<Invoice> customerInvoices,
            Map<Long, BigDecimal> outstandingByInvoice,
            List<PaymentRequest.ManualAllocation> requested,
            BigDecimal paymentAmount) {
        Set<Long> seenInvoiceIds = new HashSet<>();
        List<PaymentAllocation> allocations = new ArrayList<>();
        BigDecimal totalAllocated = ZERO;

        for (PaymentRequest.ManualAllocation item : requested) {
            if (item.getInvoiceId() == null || item.getInvoiceId() <= 0
                    || item.getAllocatedAmount() == null
                    || item.getAllocatedAmount().compareTo(ZERO) <= 0) {
                throw new ConflictException("Manual allocations require a positive invoice ID and amount");
            }
            if (!seenInvoiceIds.add(item.getInvoiceId())) {
                throw new ConflictException("An invoice may only appear once in manual allocations");
            }

            Invoice invoice = findCustomerInvoice(customerInvoices, item.getInvoiceId());
            if (invoice == null) {
                throw new ResourceNotFoundException(
                        "Invoice not found for customer with id: " + item.getInvoiceId());
            }
            BigDecimal outstanding = outstandingByInvoice.get(invoice.getId());
            if (outstanding == null || outstanding.compareTo(ZERO) <= 0) {
                throw new ConflictException("Invoice has no outstanding balance: " + invoice.getId());
            }
            if (item.getAllocatedAmount().compareTo(outstanding) > 0) {
                throw new ConflictException(
                        "Allocation exceeds invoice outstanding balance: " + invoice.getId());
            }

            allocations.add(createAllocation(invoice.getId(), item.getAllocatedAmount()));
            totalAllocated = totalAllocated.add(item.getAllocatedAmount());
        }

        if (totalAllocated.compareTo(paymentAmount) != 0) {
            throw new ConflictException("Manual allocations must add up to the payment amount");
        }
        return allocations;
    }

    private Invoice findCustomerInvoice(List<Invoice> invoices, Long invoiceId) {
        for (Invoice invoice : invoices) {
            if (invoice.getId().equals(invoiceId)) {
                return invoice;
            }
        }
        return null;
    }

    private PaymentAllocation createAllocation(Long invoiceId, BigDecimal amount) {
        PaymentAllocation allocation = new PaymentAllocation();
        allocation.setInvoiceId(invoiceId);
        allocation.setAllocatedAmount(amount);
        return allocation;
    }

    private boolean isOpen(Invoice invoice) {
        return "UNPAID".equals(invoice.getStatus()) || "PARTIALLY_PAID".equals(invoice.getStatus());
    }

    private Long getAuthenticatedUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (!(principal instanceof AuthenticatedUser authenticatedUser)) {
            throw new ConflictException("Authenticated JWT user ID is unavailable");
        }
        return authenticatedUser.id();
    }

    private List<PaymentResponse> toResponses(List<Payment> payments) {
        List<PaymentResponse> responses = new ArrayList<>();
        for (Payment payment : payments) {
            responses.add(toResponse(payment));
        }
        return responses;
    }

    private PaymentResponse toResponse(Payment payment) {
        return toResponse(payment, allocationRepository.findByPaymentIdOrderByIdAsc(payment.getId()));
    }

    private PaymentResponse toResponse(Payment payment, List<PaymentAllocation> allocations) {
        List<PaymentAllocationResponse> allocationResponses = new ArrayList<>();
        for (PaymentAllocation allocation : allocations) {
            Invoice invoice = invoiceRepository.findById(allocation.getInvoiceId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Invoice not found with id: " + allocation.getInvoiceId()));
            BigDecimal totalPaid =
                    allocationRepository.sumAllocatedAmountForInvoice(invoice.getId());
            allocationResponses.add(new PaymentAllocationResponse(
                    allocation.getInvoiceId(),
                    allocation.getAllocatedAmount(),
                    totalPaid,
                    invoice.getTotalAmount().subtract(totalPaid)));
        }
        return new PaymentResponse(
                payment.getId(),
                payment.getPaymentReference(),
                payment.getCustomerId(),
                payment.getPaymentDate(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getNotes(),
                payment.getRecordedBy(),
                payment.getCreatedAt(),
                allocationResponses);
    }
}
