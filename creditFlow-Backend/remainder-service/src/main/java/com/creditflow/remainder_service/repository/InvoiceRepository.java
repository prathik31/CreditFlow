package com.creditflow.remainder_service.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.creditflow.remainder_service.entity.Invoice;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    @Query("select i from Invoice i where i.dueDate <= :now")
    List<Invoice> findDueOrOverdue(@Param("now") LocalDateTime now);

    List<Invoice> findByCustomerId(Long customerId);
}
