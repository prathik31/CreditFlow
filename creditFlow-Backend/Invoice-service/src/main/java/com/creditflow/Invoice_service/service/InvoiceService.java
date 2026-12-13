package com.creditflow.Invoice_service.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.creditflow.Invoice_service.config.JwtAuthenticationFilter.AuthenticatedUser;
import com.creditflow.Invoice_service.dto.request.InvoiceItemRequest;
import com.creditflow.Invoice_service.dto.request.InvoiceCreateRequest;
import com.creditflow.Invoice_service.dto.request.InvoiceRequest;
import com.creditflow.Invoice_service.dto.response.InvoiceItemResponse;
import com.creditflow.Invoice_service.dto.response.InvoiceResponse;
import com.creditflow.Invoice_service.entity.Invoice;
import com.creditflow.Invoice_service.entity.InvoiceItem;
import com.creditflow.Invoice_service.entity.Product;
import com.creditflow.Invoice_service.exception.ConflictException;
import com.creditflow.Invoice_service.exception.ResourceNotFoundException;
import com.creditflow.Invoice_service.repository.InvoiceItemRepository;
import com.creditflow.Invoice_service.repository.InvoiceRepository;
import com.creditflow.Invoice_service.repository.ProductRepository;

@Service
public class InvoiceService {

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private InvoiceItemRepository invoiceItemRepository;

    @Autowired
    private ProductRepository productRepository;

    @Transactional
    public InvoiceResponse createInvoice(Long customerId, InvoiceCreateRequest request) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Customer ID must be positive");
        }

        invoiceRepository.findCustomerNameByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with id: " + customerId));

        Integer lockResult = invoiceRepository.acquireInvoiceNumberLock();

        if (lockResult == null || lockResult == 0) {
            throw new ConflictException("Unable to acquire invoice number lock");
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        invoiceRepository.releaseInvoiceNumberLock();
                    }
                });

        Long createdBy = getAuthenticatedUserId();

        LocalDateTime invoiceDate = LocalDateTime.now();

        String invoiceNumber = generateInvoiceNumber();

        BigDecimal total = BigDecimal.ZERO;

        ArrayList<InvoiceItem> items = new ArrayList<>();
        List<InvoiceItemRequest> sortedRequests = new ArrayList<>(request.getItems());
        sortedRequests.sort(Comparator.comparing(InvoiceItemRequest::getProductCode,
                String.CASE_INSENSITIVE_ORDER));
        for (InvoiceItemRequest itemRequest : sortedRequests) {
            Product product = productRepository.findByProductCodeForUpdate(itemRequest.getProductCode().trim())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product not found with code: " + itemRequest.getProductCode()));
            if (!Boolean.TRUE.equals(product.getIsActive())) {
                throw new ConflictException("Product is inactive: " + product.getProductCode());
            }
            BigDecimal quantity = itemRequest.getQuantity();
            if (product.getQuantity().compareTo(quantity) < 0) {
                throw new ConflictException("Insufficient stock for product: " + product.getProductCode());
            }
            BigDecimal unitPrice = product.getUnitPrice();

            BigDecimal lineTotal = quantity.multiply(unitPrice)
                    .setScale(2, RoundingMode.HALF_UP);

            total = total.add(lineTotal);

            items.add(InvoiceItem.builder()
                    .productId(product.getId())
                    .productName(product.getProductName())
                    .quantity(quantity)
                    .unitPrice(unitPrice)
                    .lineTotal(lineTotal)
                    .build());
            product.setQuantity(product.getQuantity().subtract(quantity));
        }
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invoice total must be greater than zero");
        }

        Invoice invoice = invoiceRepository.saveAndFlush(
                Invoice.builder()
                        .invoiceNumber(invoiceNumber)
                        .customerId(customerId)
                        .invoiceDate(invoiceDate)
                        .dueDate(invoiceDate.plusHours(24))
                        .totalAmount(total)
                        .status("UNPAID")
                        .createdBy(createdBy)
                        .createdAt(invoiceDate)
                        .updatedAt(invoiceDate)
                        .build()
        );

        for (InvoiceItem item : items) {
            item.setInvoiceId(invoice.getId());
        }
        productRepository.flush();
        invoiceItemRepository.saveAll(items);

        return toResponse(invoice, items);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + id));
        return toResponse(invoice, invoiceItemRepository.findByInvoiceId(id));
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAllInvoices() {
        List<InvoiceResponse> responses = new ArrayList<>();
        for (Invoice invoice : invoiceRepository.findAll()) {
            responses.add(toResponse(invoice, invoiceItemRepository.findByInvoiceId(invoice.getId())));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getInvoicesByCustomerId(Long customerId) {
        List<InvoiceResponse> responses = new ArrayList<>();
        for (Invoice invoice : invoiceRepository.findByCustomerId(customerId)) {
            responses.add(toResponse(invoice, invoiceItemRepository.findByInvoiceId(invoice.getId())));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getInvoicesByCustomerName(String customerName) {
        if (customerName == null || customerName.isBlank()) {
            throw new IllegalArgumentException("Customer name is required");
        }

        List<InvoiceResponse> responses = new ArrayList<>();
        for (Invoice invoice : invoiceRepository.findByCustomerNameContainingIgnoreCase(customerName.trim())) {
            responses.add(toResponse(invoice, invoiceItemRepository.findByInvoiceId(invoice.getId())));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceByNumber(String invoiceNumber) {
        Invoice invoice = invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Invoice not found with number: " + invoiceNumber));
        return toResponse(invoice, invoiceItemRepository.findByInvoiceId(invoice.getId()));
    }

    @Transactional
    public InvoiceResponse updateInvoice(Long id, InvoiceRequest request) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + id));
        if ("PAID".equalsIgnoreCase(invoice.getStatus())) {
            throw new ConflictException("Paid invoices cannot be updated");
        }
        invoiceRepository.findCustomerNameByCustomerId(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with id: " + request.getCustomerId()));

        List<InvoiceItem> oldItems = invoiceItemRepository.findByInvoiceId(id);

        List<Long> productIds = new ArrayList<>();
        for (InvoiceItem item : oldItems) {
            if (item.getProductId() != null && !productIds.contains(item.getProductId())) {
                productIds.add(item.getProductId());
            }
        }

        List<String> productCodes = new ArrayList<>();
        for (InvoiceItemRequest item : request.getItems()) {
            String productCode = item.getProductCode().trim();
            if (!productCodes.contains(productCode)) {
                productCodes.add(productCode);
            }
        }
        productCodes.sort(String.CASE_INSENSITIVE_ORDER);
        for (String productCode : productCodes) {
            Product product = productRepository.findByProductCode(productCode)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product not found with code: " + productCode));
            if (!productIds.contains(product.getId())) {
                productIds.add(product.getId());
            }
        }
        Collections.sort(productIds);
        List<Product> lockedProducts = productIds.isEmpty()
                ? new ArrayList<>()
                : productRepository.findByIdInOrderByIdAscForUpdate(productIds);

        restoreStock(oldItems, lockedProducts);

        invoice.setCustomerId(request.getCustomerId());
        invoice.setUpdatedAt(LocalDateTime.now());

        BigDecimal total = BigDecimal.ZERO;
        ArrayList<InvoiceItem> items = new ArrayList<>();
        for (InvoiceItemRequest itemRequest : request.getItems()) {
            Product product = null;
            for (Product lockedProduct : lockedProducts) {
                if (lockedProduct.getProductCode().equalsIgnoreCase(itemRequest.getProductCode().trim())) {
                    product = lockedProduct;
                    break;
                }
            }
            if (product == null) {
                throw new ResourceNotFoundException(
                        "Product not found with code: " + itemRequest.getProductCode());
            }
            if (!Boolean.TRUE.equals(product.getIsActive())) {
                throw new ConflictException("Product is inactive: " + product.getProductCode());
            }
            BigDecimal quantity = itemRequest.getQuantity();
            if (product.getQuantity().compareTo(quantity) < 0) {
                throw new ConflictException("Insufficient stock for product: " + product.getProductCode());
            }
            BigDecimal unitPrice = product.getUnitPrice();
            BigDecimal lineTotal = quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);

            items.add(InvoiceItem.builder()
                    .invoiceId(id)
                    .productId(product.getId())
                    .productName(product.getProductName())
                    .quantity(quantity)
                    .unitPrice(unitPrice)
                    .lineTotal(lineTotal)
                    .build());
            total = total.add(lineTotal);
            product.setQuantity(product.getQuantity().subtract(quantity));
        }

        invoice.setTotalAmount(total);
        invoiceRepository.saveAndFlush(invoice);
        invoiceItemRepository.deleteByInvoiceId(id);
        productRepository.flush();
        invoiceItemRepository.saveAll(items);

        return toResponse(invoice, items);
    }

    @Transactional
    public void deleteInvoice(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + id));
        if ("PAID".equalsIgnoreCase(invoice.getStatus())) {
            throw new ConflictException("Paid invoices cannot be deleted");
        }

        List<InvoiceItem> items = invoiceItemRepository.findByInvoiceId(id);
        List<Long> productIds = new ArrayList<>();
        for (InvoiceItem item : items) {
            if (item.getProductId() != null && !productIds.contains(item.getProductId())) {
                productIds.add(item.getProductId());
            }
        }
        Collections.sort(productIds);
        List<Product> lockedProducts = productIds.isEmpty()
                ? new ArrayList<>()
                : productRepository.findByIdInOrderByIdAscForUpdate(productIds);
        restoreStock(items, lockedProducts);
        invoiceItemRepository.deleteByInvoiceId(id);
        productRepository.flush();
        invoiceRepository.delete(invoice);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getOverdueInvoices() {
        List<InvoiceResponse> responses = new ArrayList<>();
        for (Invoice invoice : invoiceRepository.findOverdueInvoices(LocalDateTime.now())) {
            responses.add(toResponse(invoice, invoiceItemRepository.findByInvoiceId(invoice.getId())));
        }
        return responses;
    }

    private String generateInvoiceNumber() {
        long next = invoiceRepository.findMaxInvoiceSequence() + 1;
        return String.format("INV-%04d", next);
    }

    private Long getAuthenticatedUserId() {
        Object principal = SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        if (!(principal instanceof AuthenticatedUser authenticatedUser)) {
            throw new ConflictException("Authenticated JWT user ID is unavailable");
        }
        return authenticatedUser.id();
    }

    private void restoreStock(List<InvoiceItem> items, List<Product> lockedProducts) {
        for (InvoiceItem item : items) {
            if (item.getProductId() == null) {
                continue;
            }
            Product product = null;
            for (Product lockedProduct : lockedProducts) {
                if (lockedProduct.getId().equals(item.getProductId())) {
                    product = lockedProduct;
                    break;
                }
            }
            if (product == null) {
                throw new ResourceNotFoundException(
                        "Product not found with id: " + item.getProductId());
            }
            product.setQuantity(product.getQuantity().add(item.getQuantity()));
        }
    }

    private InvoiceResponse toResponse(Invoice invoice, List<InvoiceItem> items) {
        String customerName = invoiceRepository.findCustomerNameByCustomerId(invoice.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with id: " + invoice.getCustomerId()));

        List<InvoiceItemResponse> itemResponses = new ArrayList<>();
        for (InvoiceItem item : items) {
            itemResponses.add(toItemResponse(item));
        }

        return InvoiceResponse.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .customerId(invoice.getCustomerId())
                .customerName(customerName)
                .invoiceDate(invoice.getInvoiceDate())
                .dueDate(invoice.getDueDate())
                .totalAmount(invoice.getTotalAmount())
                .status(invoice.getStatus())
                .createdBy(invoice.getCreatedBy())
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .items(itemResponses)
                .build();
    }

    private InvoiceItemResponse toItemResponse(InvoiceItem item) {
        return InvoiceItemResponse.builder()
                .productName(item.getProductName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .lineTotal(item.getLineTotal())
                .build();
    }
}
