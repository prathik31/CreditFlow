package com.creditflow.remainder_service.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.creditflow.remainder_service.entity.ReminderRecord;
import com.creditflow.remainder_service.enums.ReminderStatus;

import jakarta.persistence.LockModeType;

public interface ReminderRepository extends JpaRepository<ReminderRecord, Long> {
    boolean existsByIdempotencyKey(String idempotencyKey);

    Optional<ReminderRecord> findByIdempotencyKey(String idempotencyKey);

    List<ReminderRecord> findAllByOrderByCreatedAtDescIdDesc();

    List<ReminderRecord> findByInvoiceIdOrderByCreatedAtDescIdDesc(Long invoiceId);

    List<ReminderRecord> findByCustomerIdOrderByCreatedAtDescIdDesc(Long customerId);

    List<ReminderRecord> findByStatusOrderByScheduledAtAscIdAsc(ReminderStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReminderRecord r where r.status = com.creditflow.remainder_service.enums.ReminderStatus.PENDING and r.scheduledAt <= :now")
    List<ReminderRecord> findDuePendingForUpdate(@Param("now") LocalDateTime now);

    List<ReminderRecord> findByInvoiceIdAndStatus(Long invoiceId, ReminderStatus status);

    long countByInvoiceIdAndReminderType(Long invoiceId,
            com.creditflow.remainder_service.enums.ReminderType reminderType);

    @Modifying
    @Query("update ReminderRecord r set r.status = com.creditflow.remainder_service.enums.ReminderStatus.CANCELLED, r.lastError = null where r.invoiceId = :invoiceId and r.status = com.creditflow.remainder_service.enums.ReminderStatus.PENDING")
    int cancelPendingByInvoiceId(@Param("invoiceId") Long invoiceId);
}
