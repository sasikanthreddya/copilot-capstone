package com.ecart.cartservice.service;

import com.ecart.cartservice.client.InventoryClient;
import com.ecart.cartservice.client.ProductClient;
import com.ecart.cartservice.domain.Cart;
import com.ecart.cartservice.domain.CartItem;
import com.ecart.cartservice.dto.CartResponse;
import com.ecart.cartservice.dto.OutOfStockItemResponse;
import com.ecart.cartservice.dto.RemovedItemResponse;
import com.ecart.cartservice.dto.SuggestedProductResponse;
import com.ecart.cartservice.exception.CartItemNotFoundException;
import com.ecart.cartservice.exception.InsufficientStockException;
import com.ecart.cartservice.repository.CartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ECART-2 (add) and ECART-3 (change quantity, soft-remove/undo,
 * out-of-stock suggestions) cart-write logic.
 */
@Service
public class CartService {

    private static final int SIMILAR_PRODUCTS_LIMIT = 4;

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

        CartItem existing = cart.findActiveItemByProductId(productId);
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
        return cartMapper.toResponse(cart, messages, List.of(), List.of());
    }

    /**
     * ECART-3: change an item's quantity (FR-1 to FR-8). {@code quantity ==
     * 0} auto-removes the line (FR-2, FR-9); a quantity exceeding stock is
     * clamped and succeeds (FR-4) rather than rejected; a line found out of
     * stock is soft-removed with suggested alternatives (FR-10).
     */
    @Transactional
    public CartResponse changeQuantity(UUID cartId, UUID itemId, int quantity) {
        Cart cart = cartRepository.findById(cartId).orElseThrow();
        Instant now = Instant.now();
        cart.purgeExpiredRemovedItems(now);

        CartItem item = cart.findItemById(itemId);
        if (item == null || !item.isActive()) {
            throw new CartItemNotFoundException(itemId);
        }

        if (quantity == 0) {
            item.softRemove(now);
            cart.touch();
            RemovedItemResponse removed = toRemovedItemResponse(item);
            return cartMapper.toResponse(cart, Map.of(), List.of(removed), List.of());
        }

        int availableQuantity = inventoryClient.getAvailableQuantity(item.getProductId());

        if (availableQuantity == 0) {
            item.softRemove(now);
            cart.touch();
            OutOfStockItemResponse outOfStock = toOutOfStockItemResponse(item, 0,
                    "This item just went out of stock.");
            RemovedItemResponse removed = toRemovedItemResponse(item);
            return cartMapper.toResponse(cart, Map.of(), List.of(removed), List.of(outOfStock));
        }

        Map<UUID, String> messages = Map.of();
        if (quantity > availableQuantity) {
            item.setQuantity(availableQuantity);
            messages = Map.of(itemId, "Only " + availableQuantity + " left in stock.");
        } else {
            item.setQuantity(quantity);
        }
        cart.touch();

        return cartMapper.toResponse(cart, messages, List.of(), List.of());
    }

    /**
     * ECART-3 FR-9/FR-11: restore a soft-removed line within its 1-hour
     * undo window, clamping to current stock if it has since dropped.
     */
    @Transactional
    public CartResponse restoreItem(UUID cartId, UUID itemId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow();
        Instant now = Instant.now();
        cart.purgeExpiredRemovedItems(now);

        CartItem item = cart.findItemById(itemId);
        if (item == null || item.isActive()) {
            throw new CartItemNotFoundException(itemId);
        }

        int availableQuantity = inventoryClient.getAvailableQuantity(item.getProductId());
        if (availableQuantity == 0) {
            throw new InsufficientStockException(0);
        }

        if (item.getQuantity() > availableQuantity) {
            item.setQuantity(availableQuantity);
        }
        item.restore();
        cart.touch();

        return cartMapper.toResponse(cart, Map.of(), List.of(), List.of());
    }

    /**
     * ECART-4: a confirmed, non-undoable remove (FR-1 to FR-8), distinct
     * from ECART-3's quantity-to-0 soft-remove/undo path. Requires the
     * item to be ACTIVE (design-review DR-1) so a line ECART-3 already
     * soft-removed and left pending undo is never hard-deleted here.
     * {@code cart.touch()} bumps the cart's version (DR-2) so a concurrent
     * write is detectable as 409 CONCURRENT_UPDATE, same as every other
     * cart-write method.
     */
    @Transactional
    public CartResponse removeItem(UUID cartId, UUID itemId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow();
        CartItem item = cart.findItemById(itemId);
        if (item == null || !item.isActive()) {
            throw new CartItemNotFoundException(itemId);
        }

        cart.removeItem(itemId);
        cart.touch();

        return cartMapper.toResponse(cart, Map.of(), List.of(), List.of());
    }

    private RemovedItemResponse toRemovedItemResponse(CartItem item) {
        ProductClient.ProductDetails product = productClient.getProduct(item.getProductId());
        return new RemovedItemResponse(item.getId(), item.getProductId(), product.name(),
                item.getQuantity(), item.getUndoExpiresAt());
    }

    private OutOfStockItemResponse toOutOfStockItemResponse(CartItem item, int availableQuantity, String message) {
        ProductClient.ProductDetails product = productClient.getProduct(item.getProductId());
        List<SuggestedProductResponse> suggestions = productClient
                .getSimilarProducts(item.getProductId(), SIMILAR_PRODUCTS_LIMIT)
                .stream()
                .map(p -> new SuggestedProductResponse(p.productId(), p.name(), p.unitPrice()))
                .toList();
        return new OutOfStockItemResponse(item.getId(), item.getProductId(), product.name(),
                availableQuantity, message, suggestions);
    }
}
