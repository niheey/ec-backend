package com.example.ec.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service // 処理係としてSpringに登録する
public class ProductService {

    private final ProductRepository productRepository;

    // Springが、ここにRepositoryを渡してくれる
    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true) // DBを読むだけの処理、という宣言
    public Page<ProductResponse> findAll(int page, int size) {
        return productRepository.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(page, size)) // 指定した部分だけ取り出す
                .map(ProductResponse::from); // 1件ずつ詰め替える
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return productRepository.findById(id) // 番号で探す
                .map(ProductResponse::from) // あれば、外に見せる形に詰め替える
                .orElseThrow(() -> new ProductNotFoundException(id)); // なければ、例外を投げる
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        Product product = new Product(request.name(), request.description(), request.price());
        Product saved = productRepository.save(product);
        return ProductResponse.from(saved);
    }

    @Transactional
    public ProductResponse update(Long id, ProductUpdateRequest request) {
        // ① 番号で探す。なければ例外
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        // ② 値を変える
        product.update(request.name(), request.description(), request.price());

        // ③ 外に見せる形にして返す
        return ProductResponse.from(product);
    }
}