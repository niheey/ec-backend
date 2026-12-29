package com.example.ec.product;

import java.util.List;

public record ProductListResponse(List<ProductResponse> products, int page, int size, long totalCount) {
}