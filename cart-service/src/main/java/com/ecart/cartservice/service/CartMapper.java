package com.ecart.cartservice.service;

import com.ecart.cartservice.client.InventoryClient;
import com.ecart.cartservice.client.ProductClient;
import com.ecart.cartservice.domain.Cart;
import com.ecart.cartservice.domain.CartItem;
import com.ecart.cartservice.dto.CartItemResponse;
import com.ecart.cartservice.dto.CartResponse;
import com.ecart.cartservice.dto.OutOfStockItemResponse;
import com.ecart.cartservice.dto.RemovedItemResponse;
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
     * @param removedItems a line this request just soft-removed (ECART-3
     *                     FR-9), or empty.
     * @param outOfStockItems a line found out of stock during this request
     *                        (ECART-3 FR-10), or empty.
     */
    CartResponse toResponse(Cart cart, Map<UUID, String> itemMessages,
                             List<RemovedItemResponse> removedItems,
                             List<OutOfStockItemResponse> outOfStockItems) {
        List<CartItemResponse> items = cart.getItems().stream()
                .filter(CartItem::isActive)
                .map(item -> toItemResponse(item, itemMessages.get(item.getId())))
                .toList();

        BigDecimal total = items.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int itemCount = items.stream().mapToInt(CartItemResponse::quantity).sum();

        return new CartResponse(cart.getId(), items, itemCount, total, "USD", cart.getUpdatedAt(),
                removedItems, outOfStockItems);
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
