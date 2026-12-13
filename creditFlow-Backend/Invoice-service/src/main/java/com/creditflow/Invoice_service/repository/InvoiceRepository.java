package com.creditflow.Invoice_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.creditflow.Invoice_service.entity.Invoice;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface  InvoiceRepository extends JpaRepository<Invoice,Long>{
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);
    List<Invoice> findByCustomerId(Long customerId);

    @Query(value = """
            select coalesce(max(cast(substring(invoice_number, 5) as unsigned)), 0)
            from invoices
            where invoice_number like 'INV-%'
            """, nativeQuery = true)
    Long findMaxInvoiceSequence();

    @Query(value = "select c.customer_name from customers c where c.id = :customerId", nativeQuery = true)
    Optional<String> findCustomerNameByCustomerId(@Param("customerId") Long customerId);

    @Query(value = """
            select distinct i.*
            from invoices i
            join customers c on c.id = i.customer_id
            where lower(c.customer_name) like lower(concat('%', :customerName, '%'))
            """, nativeQuery = true)
    List<Invoice> findByCustomerNameContainingIgnoreCase(@Param("customerName") String customerName);

    @Query("select i from Invoice i where i.dueDate < :now and i.status not in ('PAID','CANCELLED')")
    List<Invoice> findOverdueInvoices(@Param("now") LocalDateTime now);

    @Query(value = "select get_lock('creditflow_invoice_number', 10)", nativeQuery = true)
    Integer acquireInvoiceNumberLock();

    @Query(value = "select release_lock('creditflow_invoice_number')", nativeQuery = true)
    Integer releaseInvoiceNumberLock();
}
