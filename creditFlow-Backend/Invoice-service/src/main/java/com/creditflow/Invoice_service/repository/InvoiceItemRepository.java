package com.creditflow.Invoice_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.creditflow.Invoice_service.entity.InvoiceItem;

public interface  InvoiceItemRepository extends JpaRepository<InvoiceItem,Long>{
    java.util.List<InvoiceItem> findByInvoiceId(Long invoiceId);
    void deleteByInvoiceId(Long invoiceId);
}
