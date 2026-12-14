package com.ecart.productservice.repository;

import com.ecart.productservice.domain.Product;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    /**
     * ECART-3 FR-10: active products sharing a category, excluding the
     * product itself, for the out-of-stock "similar products" suggestion.
     */
    List<Product> findByCategoryAndActiveTrueAndIdNot(String category, UUID id, Pageable pageable);
}
