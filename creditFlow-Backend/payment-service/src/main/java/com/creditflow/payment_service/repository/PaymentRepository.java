package com.creditflow.payment_service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.creditflow.payment_service.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findAllByOrderByPaymentDateDescIdDesc();

    List<Payment> findByCustomerIdOrderByPaymentDateDescIdDesc(Long customerId);

    Optional<Payment> findByPaymentReference(String paymentReference);

    @Query(value = "select count(*) from customers where id = :customerId", nativeQuery = true)
    Long countCustomerById(@Param("customerId") Long customerId);

    @Query(value = """
            select distinct p.*
            from payments p
            join payment_allocations a on a.payment_id = p.id
            where a.invoice_id = :invoiceId
            order by p.payment_date desc, p.id desc
            """, nativeQuery = true)
    List<Payment> findByInvoiceId(@Param("invoiceId") Long invoiceId);
}
