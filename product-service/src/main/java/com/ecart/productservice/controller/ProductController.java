package com.ecart.productservice.controller;

import com.ecart.productservice.domain.Product;
import com.ecart.productservice.exception.ProductNotFoundException;
import com.ecart.productservice.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/{productId}")
    public ProductResponse getProduct(@PathVariable UUID productId) {
        Product product = findOrThrow(productId);
        return new ProductResponse(product.getId(), product.getName(), product.getPrice(), product.getCurrency());
    }

    /**
     * ECART-3 FR-10: active products sharing the given product's category,
     * excluding itself, for an out-of-stock suggestion.
     */
    @GetMapping("/{productId}/similar")
    public SimilarProductsResponse getSimilarProducts(@PathVariable UUID productId,
                                                       @RequestParam(defaultValue = "4") int limit) {
        Product product = findOrThrow(productId);
        List<SimilarProductItem> similar = productRepository
                .findByCategoryAndActiveTrueAndIdNot(product.getCategory(), productId,
                        PageRequest.of(0, limit, Sort.by("name")))
                .stream()
                .map(p -> new SimilarProductItem(p.getId(), p.getName(), p.getPrice()))
                .toList();
        return new SimilarProductsResponse(similar);
    }

    private Product findOrThrow(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }
}
