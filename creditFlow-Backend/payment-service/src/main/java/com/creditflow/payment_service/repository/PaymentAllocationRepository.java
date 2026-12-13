package com.creditflow.payment_service.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.creditflow.payment_service.entity.PaymentAllocation;

public interface PaymentAllocationRepository extends JpaRepository<PaymentAllocation, Long> {

    List<PaymentAllocation> findByPaymentIdOrderByIdAsc(Long paymentId);

    @Query("""
            select coalesce(sum(a.allocatedAmount), 0)
            from PaymentAllocation a
            where a.invoiceId = :invoiceId
            """)
    BigDecimal sumAllocatedAmountForInvoice(@Param("invoiceId") Long invoiceId);
}
