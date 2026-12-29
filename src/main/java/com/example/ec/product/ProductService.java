package com.example.ec.product;

import java.util.List;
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
    public List<ProductResponse> findAll() {
        return productRepository.findAllByOrderByCreatedAtDescIdDesc() // 新しい順に全部取り出す
                .stream() // 1件ずつ流す
                .map(ProductResponse::from) // 1件ずつ詰め替える
                .toList(); // Listに戻す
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
}