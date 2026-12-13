package com.creditflow.remainder_service.dto;

import java.time.LocalDateTime;

import com.creditflow.remainder_service.entity.ReminderRecord;
import com.creditflow.remainder_service.enums.ReminderStatus;
import com.creditflow.remainder_service.enums.ReminderType;

public record ReminderResponse(
        Long id,
        Long invoiceId,
        Long customerId,
        ReminderType reminderType,
        LocalDateTime scheduledAt,
        LocalDateTime sentAt,
        ReminderStatus status,
        Integer attemptCount,
        String lastError,
        String idempotencyKey,
        LocalDateTime createdAt) {

    public static ReminderResponse from(ReminderRecord record) {
        return new ReminderResponse(
                record.getId(), record.getInvoiceId(), record.getCustomerId(),
                record.getReminderType(), record.getScheduledAt(), record.getSentAt(),
                record.getStatus(), record.getAttemptCount(), record.getLastError(),
                record.getIdempotencyKey(), record.getCreatedAt());
    }
}
