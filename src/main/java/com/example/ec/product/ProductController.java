package com.example.ec.product;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController // 受付係として登録し、戻り値をJSONにして返す
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/products") // GETでこのURLに来たら、下のメソッドを呼ぶ
    public ProductListResponse findAll() {
        List<ProductResponse> products = productService.findAll();
        return new ProductListResponse(products);
    }

    @GetMapping("/products/{id}")
    public ProductResponse findById(@PathVariable Long id) {
        ProductResponse product = productService.findById(id);
        return product;
    }
}