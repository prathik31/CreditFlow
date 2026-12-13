package com.creditflow.remainder_service.repository;

import java.math.BigDecimal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.creditflow.remainder_service.entity.PaymentAllocation;

public interface PaymentAllocationRepository extends JpaRepository<PaymentAllocation, Long> {
    @Query("select coalesce(sum(a.allocatedAmount), 0) from PaymentAllocation a where a.invoiceId = :invoiceId")
    BigDecimal sumAllocatedAmountForInvoice(@Param("invoiceId") Long invoiceId);
}
