package com.creditflow.remainder_service.service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.creditflow.remainder_service.entity.Customer;
import com.creditflow.remainder_service.entity.Invoice;
import com.creditflow.remainder_service.enums.ReminderType;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmailService.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public EmailService(JavaMailSender mailSender,
                        @Value("${mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void sendReminder(Customer customer, Invoice invoice, BigDecimal amountPaid,
                             BigDecimal outstanding, ReminderType reminderType) {
        if (customer == null || customer.getEmail() == null
                || !customer.getEmail().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Customer has a missing or invalid email address");
        }

        Exception lastFailure = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                helper.setFrom(fromAddress);
                helper.setTo(customer.getEmail().trim());
                helper.setSubject(reminderType == ReminderType.FIRST_REMINDER
                        ? "Payment Reminder - Invoice " + invoice.getInvoiceNumber()
                        : "Follow-Up Payment Reminder - Invoice " + invoice.getInvoiceNumber());
                helper.setText(buildHtml(customer, invoice, amountPaid, outstanding, reminderType), true);
                mailSender.send(message);
                LOGGER.info("Reminder email sent for invoice {}", invoice.getId());
                return;
            } catch (Exception exception) {
                lastFailure = exception;
                LOGGER.warn("Email attempt {} failed for invoice {}",
                        attempt, invoice.getId());
                if (attempt < 3) {
                    try {
                        Thread.sleep(attempt * 1000L);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        throw new RuntimeException(lastFailure == null
                ? "Email delivery failed"
                : lastFailure.getMessage(), lastFailure);
    }

    private String buildHtml(Customer customer, Invoice invoice, BigDecimal amountPaid,
                             BigDecimal outstanding, ReminderType reminderType) {
        String heading = reminderType == ReminderType.FIRST_REMINDER
                ? "Payment Reminder"
                : "Polite Follow-Up Payment Reminder";
        return """
                <html><body>
                <h2>%s</h2>
                <p>Dear %s,</p>
                <p>This is a friendly reminder from CreditFlow regarding your outstanding invoice.</p>
                <table border="1" cellpadding="8" cellspacing="0">
                  <tr><td>Invoice Number</td><td>%s</td></tr>
                  <tr><td>Invoice Date</td><td>%s</td></tr>
                  <tr><td>Due Date</td><td>%s</td></tr>
                  <tr><td>Total Invoice Amount</td><td>₹%s</td></tr>
                  <tr><td>Amount Paid</td><td>₹%s</td></tr>
                  <tr><td>Outstanding Balance</td><td>₹%s</td></tr>
                </table>
                <p>Kindly arrange payment of the remaining balance at your earliest convenience.</p>
                <p>If you have already made the payment, please disregard this reminder.</p>
                <p>Thank you for your business.<br>Regards,<br>CreditFlow Accounts Team</p>
                </body></html>
                """.formatted(
                heading,
                escape(customer.getCustomerName()),
                escape(invoice.getInvoiceNumber()),
                invoice.getInvoiceDate().format(DATE_FORMAT),
                invoice.getDueDate().format(DATE_FORMAT),
                invoice.getTotalAmount().setScale(2, java.math.RoundingMode.HALF_UP),
                amountPaid == null ? "0.00" : amountPaid.setScale(2, java.math.RoundingMode.HALF_UP),
                outstanding.setScale(2, java.math.RoundingMode.HALF_UP));
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
