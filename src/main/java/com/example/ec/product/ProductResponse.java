package com.example.ec.product;

public record ProductResponse(Long id, String name, String description, Long price) {

    static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice());
    }
}