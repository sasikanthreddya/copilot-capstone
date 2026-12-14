package com.ecart.cartservice.service;

import com.ecart.cartservice.client.InventoryClient;
import com.ecart.cartservice.client.ProductClient;
import com.ecart.cartservice.domain.Cart;
import com.ecart.cartservice.domain.CartItem;
import com.ecart.cartservice.dto.CartItemResponse;
import com.ecart.cartservice.dto.CartResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
class CartMapper {

    private final InventoryClient inventoryClient;
    private final ProductClient productClient;

    CartMapper(InventoryClient inventoryClient, ProductClient productClient) {
        this.inventoryClient = inventoryClient;
        this.productClient = productClient;
    }

    /**
     * @param itemMessages keyed by {@link CartItem#getId()}; carries the
     *                     stock-limit message for a line that was just
     *                     clamped by this request (ECART-2 FR-5).
     */
    CartResponse toResponse(Cart cart, Map<UUID, String> itemMessages) {
        List<CartItemResponse> items = cart.getItems().stream()
                .map(item -> toItemResponse(item, itemMessages.get(item.getId())))
                .toList();

        BigDecimal total = items.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int itemCount = items.stream().mapToInt(CartItemResponse::quantity).sum();

        return new CartResponse(cart.getId(), items, itemCount, total, "USD", cart.getUpdatedAt());
    }

    private CartItemResponse toItemResponse(CartItem item, String message) {
        int availableQuantity = inventoryClient.getAvailableQuantity(item.getProductId());
        ProductClient.ProductDetails product = productClient.getProduct(item.getProductId());
        return new CartItemResponse(
                item.getId(),
                item.getProductId(),
                product.name(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.lineTotal(),
                availableQuantity,
                message
        );
    }
}
