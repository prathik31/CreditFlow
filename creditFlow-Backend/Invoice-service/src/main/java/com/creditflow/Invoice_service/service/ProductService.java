package com.creditflow.Invoice_service.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.creditflow.Invoice_service.dto.request.ProductCreateRequest;
import com.creditflow.Invoice_service.dto.request.ProductPriceRequest;
import com.creditflow.Invoice_service.dto.request.ProductQuantityRequest;
import com.creditflow.Invoice_service.dto.response.ProductResponse;
import com.creditflow.Invoice_service.entity.Product;
import com.creditflow.Invoice_service.exception.ConflictException;
import com.creditflow.Invoice_service.exception.ResourceNotFoundException;
import com.creditflow.Invoice_service.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request) {
        Integer lockResult = productRepository.acquireProductCodeLock();
        if (lockResult == null || lockResult == 0) {
            throw new ConflictException("Unable to acquire product code lock");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                productRepository.releaseProductCodeLock();
            }
        });

        long next = productRepository.findMaxProductSequence() + 1L;
        String productCode = String.format("PRD-%04d", next);
        if (productRepository.existsByProductCode(productCode)) {
            throw new ConflictException("Product code already exists: " + productCode);
        }
        Product product = Product.builder()
                .productCode(productCode)
                .productName(request.getProductName().trim())
                .quantity(request.getQuantity())
                .unitPrice(request.getUnitPrice())
                .isActive(true)
                .build();
        return toResponse(productRepository.saveAndFlush(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        List<ProductResponse> responses = new ArrayList<>();
        for (Product product : productRepository.findByIsActiveTrue()) {
            responses.add(toResponse(product));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductByCode(String productCode) {
        if (productCode == null || productCode.isBlank()) {
            throw new IllegalArgumentException("Product code is required");
        }
        Product product = productRepository.findByProductCode(productCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found with code: " + productCode));
        return toResponse(product);
    }

    @Transactional
    public ProductResponse addQuantity(String productCode, ProductQuantityRequest request) {
        Product product = findActiveProductForUpdate(productCode);
        product.setQuantity(product.getQuantity().add(request.getQuantity()));
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updatePrice(String productCode, ProductPriceRequest request) {
        Product product = findActiveProductForUpdate(productCode);
        product.setUnitPrice(request.getUnitPrice());
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(String productCode) {
        Product product = findActiveProductForUpdate(productCode);
        product.setIsActive(false);
        productRepository.save(product);
    }

    private Product findActiveProductForUpdate(String productCode) {
        Product product = productRepository.findByProductCodeForUpdate(productCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found with code: " + productCode));
        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new ConflictException("Product is inactive: " + product.getProductCode());
        }
        return product;
    }

    private ProductResponse toResponse(Product product) {
        return ProductResponse.builder()
                .productCode(product.getProductCode())
                .productName(product.getProductName())
                .quantity(product.getQuantity())
                .unitPrice(product.getUnitPrice())
                .isActive(product.getIsActive())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
