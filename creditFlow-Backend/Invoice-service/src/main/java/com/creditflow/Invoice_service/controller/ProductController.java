package com.creditflow.Invoice_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.creditflow.Invoice_service.dto.request.ProductCreateRequest;
import com.creditflow.Invoice_service.dto.request.ProductPriceRequest;
import com.creditflow.Invoice_service.dto.request.ProductQuantityRequest;
import com.creditflow.Invoice_service.dto.response.ProductResponse;
import com.creditflow.Invoice_service.service.ProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/products")
@PreAuthorize("hasRole('ADMIN')")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request));
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllProducts());
    }

    @GetMapping("/code/{productCode}")
    public ResponseEntity<ProductResponse> getProductByCode(@PathVariable String productCode) {
        return ResponseEntity.ok(productService.getProductByCode(productCode));
    }

    @PatchMapping("/{productCode}/quantity")
    public ResponseEntity<ProductResponse> addQuantity(
            @PathVariable String productCode,
            @Valid @RequestBody ProductQuantityRequest request) {
        return ResponseEntity.ok(productService.addQuantity(productCode, request));
    }

    @PutMapping("/{productCode}/price")
    public ResponseEntity<ProductResponse> updatePrice(
            @PathVariable String productCode,
            @Valid @RequestBody ProductPriceRequest request) {
        return ResponseEntity.ok(productService.updatePrice(productCode, request));
    }

    @DeleteMapping("/{productCode}")
    public ResponseEntity<Void> deleteProduct(@PathVariable String productCode) {
        productService.deleteProduct(productCode);
        return ResponseEntity.noContent().build();
    }
}
