package com.creditflow.payment_service.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.creditflow.payment_service.entity.Invoice;
import jakarta.persistence.LockModeType;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i
            from Invoice i
            where i.customerId = :customerId
            order by i.invoiceDate asc, i.id asc
            """)
    List<Invoice> findByCustomerIdForUpdate(@Param("customerId") Long customerId);
}
