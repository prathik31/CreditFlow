package com.creditflow.remainder_service.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.creditflow.remainder_service.dto.OverdueInvoiceResponse;
import com.creditflow.remainder_service.dto.ReminderResponse;
import com.creditflow.remainder_service.entity.Customer;
import com.creditflow.remainder_service.entity.Invoice;
import com.creditflow.remainder_service.entity.ReminderRecord;
import com.creditflow.remainder_service.enums.ReminderStatus;
import com.creditflow.remainder_service.enums.ReminderType;
import com.creditflow.remainder_service.repository.CustomerRepository;
import com.creditflow.remainder_service.repository.InvoiceRepository;
import com.creditflow.remainder_service.repository.PaymentAllocationRepository;
import com.creditflow.remainder_service.repository.ReminderRepository;

@Service
public class ReminderService {
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final ReminderRepository reminderRepository;
    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final PaymentAllocationRepository allocationRepository;
    private final EmailService emailService;

    public ReminderService(ReminderRepository reminderRepository,
                           InvoiceRepository invoiceRepository,
                           CustomerRepository customerRepository,
                           PaymentAllocationRepository allocationRepository,
                           EmailService emailService) {
        this.reminderRepository = reminderRepository;
        this.invoiceRepository = invoiceRepository;
        this.customerRepository = customerRepository;
        this.allocationRepository = allocationRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void processCycle() {
        LocalDateTime now = LocalDateTime.now();
        for (Invoice invoice : invoiceRepository.findDueOrOverdue(now)) {
            BigDecimal paid = allocationRepository.sumAllocatedAmountForInvoice(invoice.getId());
            BigDecimal outstanding = invoice.getTotalAmount().subtract(paid).max(ZERO);
            if ("PAID".equalsIgnoreCase(invoice.getStatus()) || outstanding.compareTo(ZERO) == 0) {
                reminderRepository.cancelPendingByInvoiceId(invoice.getId());
                continue;
            }
            createFirstReminderIfMissing(invoice, now);
        }

        for (ReminderRecord reminder : reminderRepository.findDuePendingForUpdate(now)) {
            processReminder(reminder, now);
        }
    }

    private void createFirstReminderIfMissing(Invoice invoice, LocalDateTime now) {
        String key = "invoice-" + invoice.getId() + "-FIRST_REMINDER";
        if (reminderRepository.existsByIdempotencyKey(key)) {
            return;
        }
        try {
            reminderRepository.save(ReminderRecord.builder()
                    .invoiceId(invoice.getId())
                    .customerId(invoice.getCustomerId())
                    .reminderType(ReminderType.FIRST_REMINDER)
                    .scheduledAt(now)
                    .status(ReminderStatus.PENDING)
                    .attemptCount(0)
                    .idempotencyKey(key)
                    .createdAt(now)
                    .build());
        } catch (DataIntegrityViolationException ignored) {
            // Concurrent scheduler executions may create the same key safely.
        }
    }

    private void processReminder(ReminderRecord reminder, LocalDateTime now) {
        Invoice invoice = invoiceRepository.findById(reminder.getInvoiceId()).orElse(null);
        if (invoice == null) {
            failReminder(reminder, "Invoice not found", now);
            return;
        }
        BigDecimal paid = allocationRepository.sumAllocatedAmountForInvoice(invoice.getId());
        BigDecimal outstanding = invoice.getTotalAmount().subtract(paid).max(ZERO);
        if ("PAID".equalsIgnoreCase(invoice.getStatus()) || outstanding.compareTo(ZERO) == 0) {
            reminder.setStatus(ReminderStatus.CANCELLED);
            reminder.setLastError(null);
            reminderRepository.save(reminder);
            return;
        }
        Customer customer = customerRepository.findById(invoice.getCustomerId()).orElse(null);
        try {
            emailService.sendReminder(customer, invoice, paid, outstanding, reminder.getReminderType());
            reminder.setStatus(ReminderStatus.SENT);
            reminder.setSentAt(now);
            reminder.setAttemptCount(reminder.getAttemptCount() + 1);
            reminder.setLastError(null);
            reminderRepository.save(reminder);

            if (reminder.getReminderType() == ReminderType.FIRST_REMINDER) {
                scheduleFollowUp(invoice, now.plusMinutes(3), 1);
            } else {
                scheduleFollowUp(invoice, now.plusMinutes(3),
                        countFollowUps(invoice.getId()) + 1);
            }
        } catch (Exception exception) {
            failReminder(reminder,
                    exception.getMessage() == null ? "Email delivery failed" : exception.getMessage(),
                    now);
        }
    }

    private void scheduleFollowUp(Invoice invoice, LocalDateTime scheduledAt, int sequence) {
        String key = "invoice-" + invoice.getId() + "-FOLLOW_UP-" + sequence;
        if (reminderRepository.existsByIdempotencyKey(key)) {
            return;
        }
        try {
            reminderRepository.save(ReminderRecord.builder()
                    .invoiceId(invoice.getId())
                    .customerId(invoice.getCustomerId())
                    .reminderType(ReminderType.FOLLOW_UP)
                    .scheduledAt(scheduledAt)
                    .status(ReminderStatus.PENDING)
                    .attemptCount(0)
                    .idempotencyKey(key)
                    .createdAt(LocalDateTime.now())
                    .build());
        } catch (DataIntegrityViolationException ignored) {
            // Unique idempotency key prevents duplicate follow-up records.
        }
    }

    private int countFollowUps(Long invoiceId) {
        return (int) reminderRepository.countByInvoiceIdAndReminderType(
                invoiceId, ReminderType.FOLLOW_UP);
    }

    private void failReminder(ReminderRecord reminder, String error, LocalDateTime now) {
        reminder.setStatus(ReminderStatus.FAILED);
        reminder.setAttemptCount(reminder.getAttemptCount() + 1);
        reminder.setLastError(error.length() > 1000 ? error.substring(0, 1000) : error);
        reminderRepository.save(reminder);
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> getAll() {
        return reminderRepository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .map(ReminderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ReminderResponse getById(Long id) {
        return reminderRepository.findById(id).map(ReminderResponse::from).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> getByInvoice(Long invoiceId) {
        return reminderRepository.findByInvoiceIdOrderByCreatedAtDescIdDesc(invoiceId).stream()
                .map(ReminderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> getByCustomer(Long customerId) {
        return reminderRepository.findByCustomerIdOrderByCreatedAtDescIdDesc(customerId).stream()
                .map(ReminderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> getByStatus(ReminderStatus status) {
        return reminderRepository.findByStatusOrderByScheduledAtAscIdAsc(status).stream()
                .map(ReminderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<OverdueInvoiceResponse> getOverdueInvoices() {
        LocalDateTime now = LocalDateTime.now();
        List<OverdueInvoiceResponse> result = new ArrayList<>();
        for (Invoice invoice : invoiceRepository.findDueOrOverdue(now)) {
            BigDecimal paid = allocationRepository.sumAllocatedAmountForInvoice(invoice.getId());
            BigDecimal outstanding = invoice.getTotalAmount().subtract(paid).max(ZERO);
            if (!"PAID".equalsIgnoreCase(invoice.getStatus()) && outstanding.compareTo(ZERO) > 0) {
                result.add(new OverdueInvoiceResponse(
                        invoice.getId(), invoice.getInvoiceNumber(), invoice.getCustomerId(),
                        invoice.getInvoiceDate(), invoice.getDueDate(), invoice.getTotalAmount(),
                        paid, outstanding, invoice.getStatus()));
            }
        }
        return result;
    }
}
