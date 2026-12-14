package com.ecart.cartservice.service;

import com.ecart.cartservice.client.InventoryClient;
import com.ecart.cartservice.client.ProductClient;
import com.ecart.cartservice.domain.Cart;
import com.ecart.cartservice.domain.CartItem;
import com.ecart.cartservice.dto.CartResponse;
import com.ecart.cartservice.exception.InsufficientStockException;
import com.ecart.cartservice.repository.CartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * ECART-2: add a product to the cart, clamping to the stock limit instead
 * of failing when some stock remains (FR-1 to FR-5).
 */
@Service
public class CartService {

    private final CartRepository cartRepository;
    private final InventoryClient inventoryClient;
    private final ProductClient productClient;
    private final CartMapper cartMapper;

    public CartService(CartRepository cartRepository, InventoryClient inventoryClient,
                        ProductClient productClient, CartMapper cartMapper) {
        this.cartRepository = cartRepository;
        this.inventoryClient = inventoryClient;
        this.productClient = productClient;
        this.cartMapper = cartMapper;
    }

    /**
     * Each call is one transaction: a failed add leaves the cart's existing
     * lines untouched (NFR-5). {@code cartId} is loaded here (not passed in
     * as an entity) so it is a managed entity within this transaction.
     */
    @Transactional
    public CartResponse addItem(UUID cartId, UUID productId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow();
        int availableQuantity = inventoryClient.getAvailableQuantity(productId);
        if (availableQuantity == 0) {
            throw new InsufficientStockException(0);
        }

        CartItem existing = cart.findItemByProductId(productId);
        int currentQuantity = existing == null ? 0 : existing.getQuantity();
        int targetQuantity = currentQuantity + 1;

        String message = null;
        UUID clampedItemId;

        if (targetQuantity > availableQuantity) {
            targetQuantity = availableQuantity;
            message = "Only " + availableQuantity + " left in stock.";
        }

        if (existing == null) {
            ProductClient.ProductDetails product = productClient.getProduct(productId);
            CartItem newItem = CartItem.newItem(productId, targetQuantity, product.unitPrice());
            cart.addItem(newItem);
            clampedItemId = newItem.getId();
        } else {
            existing.setQuantity(targetQuantity);
            clampedItemId = existing.getId();
        }
        cart.touch();

        Map<UUID, String> messages = message == null ? Map.of() : Map.of(clampedItemId, message);
        return cartMapper.toResponse(cart, messages);
    }
}
