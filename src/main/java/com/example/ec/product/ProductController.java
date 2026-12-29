package com.example.ec.product;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController // 受付係として登録し、戻り値をJSONにして返す
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/products") // GETでこのURLに来たら、下のメソッドを呼ぶ
    public ProductListResponse findAll(@Valid @ModelAttribute ProductListRequest request) {
        Page<ProductResponse> result = productService.findAll(request.page(), request.size());
        return new ProductListResponse(result.getContent(), request.page(), request.size(), result.getTotalElements());
    }

    @GetMapping("/products/{id}")
    public ProductResponse findById(@PathVariable Long id) {
        ProductResponse product = productService.findById(id);
        return product;
    }

    @PostMapping("/products") // POSTでこのURLに来たら、下のメソッドを呼ぶ
    @ResponseStatus(HttpStatus.CREATED) // 成功したら201を返す
    public ProductResponse create(@Valid @RequestBody ProductCreateRequest request) {
        ProductResponse product = productService.create(request);
        return product;
    }

    @PutMapping("/products/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductUpdateRequest request) {
        ProductResponse product = productService.update(id, request);
        return product;
    }
}