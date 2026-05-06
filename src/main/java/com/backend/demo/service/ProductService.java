package com.backend.demo.service;

import com.backend.demo.dto.ProductDto;

import java.util.List;

public interface ProductService {
    List<ProductDto> getAllProducts();
    ProductDto getProductById(Long id);
    ProductDto createProduct(ProductDto request);
    ProductDto updateProduct(Long id, ProductDto request);
    void deleteProduct(Long id);
}
