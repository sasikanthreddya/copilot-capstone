package com.ecart.cartservice.client;

import com.ecart.cartservice.exception.ProductNotFoundException;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Reused read API: GET /api/products/{productId} (overview section 4).
 */
public interface ProductClient {

    record ProductDetails(UUID productId, String name, BigDecimal unitPrice, String currency) {
    }

    /**
     * @throws ProductNotFoundException if the product does not exist (maps to 404 PRODUCT_NOT_FOUND)
     */
    ProductDetails getProduct(UUID productId);
}
