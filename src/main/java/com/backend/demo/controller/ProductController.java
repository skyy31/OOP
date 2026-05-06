package com.backend.demo.controller;

import com.backend.demo.dto.ProductDto;
import com.backend.demo.dto.ResponseData;
import com.backend.demo.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("${api.prefix}/products")
@CrossOrigin(origins = "*")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<ProductDto>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllProducts());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<ProductDto> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResponseData> createProduct(@Valid @RequestBody ProductDto request) {
        ProductDto created = productService.createProduct(request);
        ResponseData response = new ResponseData(true, List.of("Product created successfully"), created, null);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResponseData> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductDto request) {
        ProductDto updated = productService.updateProduct(id, request);
        ResponseData response = new ResponseData(true, List.of("Product updated successfully"), updated, null);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResponseData> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        ResponseData response = new ResponseData(true, List.of("Product deleted successfully"), null, null);
        return ResponseEntity.ok(response);
    }
}
