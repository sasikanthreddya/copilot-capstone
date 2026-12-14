package com.ecart.cartservice.service;

import com.ecart.cartservice.client.InventoryClient;
import com.ecart.cartservice.client.ProductClient;
import com.ecart.cartservice.domain.Cart;
import com.ecart.cartservice.domain.CartItem;
import com.ecart.cartservice.dto.CartResponse;
import com.ecart.cartservice.exception.CartItemNotFoundException;
import com.ecart.cartservice.exception.InsufficientStockException;
import com.ecart.cartservice.repository.CartRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceChangeQuantityTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private InventoryClient inventoryClient;
    @Mock
    private ProductClient productClient;

    private CartService cartService;
    private Cart cart;
    private final UUID productId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        CartMapper cartMapper = new CartMapper(inventoryClient, productClient);
        cartService = new CartService(cartRepository, inventoryClient, productClient, cartMapper);
        cart = Cart.newShopperCart("shopper-1");
        when(cartRepository.findById(cart.getId())).thenReturn(Optional.of(cart));
        lenient().when(productClient.getProduct(productId))
                .thenReturn(new ProductClient.ProductDetails(productId, "Toy car", new BigDecimal("9.99"), "USD"));
    }

    private CartItem addActiveItem(int quantity) {
        CartItem item = CartItem.newItem(productId, quantity, new BigDecimal("9.99"));
        cart.addItem(item);
        return item;
    }

    @Test
    void changesQuantityWithinStockAndUpdatesTotals() {
        CartItem item = addActiveItem(1);
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(5);

        CartResponse response = cartService.changeQuantity(cart.getId(), item.getId(), 3);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).quantity()).isEqualTo(3);
        assertThat(response.items().get(0).lineTotal()).isEqualByComparingTo("29.97");
        assertThat(response.total()).isEqualByComparingTo("29.97");
    }

    @Test
    void clampsToAvailableStockAndReturnsMessage() {
        CartItem item = addActiveItem(1);
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(2);

        CartResponse response = cartService.changeQuantity(cart.getId(), item.getId(), 5);

        assertThat(response.items().get(0).quantity()).isEqualTo(2);
        assertThat(response.items().get(0).message()).contains("2");
    }

    @Test
    void settingQuantityToZeroSoftRemovesTheLineAndOffersUndo() {
        CartItem item = addActiveItem(2);

        CartResponse response = cartService.changeQuantity(cart.getId(), item.getId(), 0);

        assertThat(response.items()).isEmpty();
        assertThat(response.removedItems()).hasSize(1);
        assertThat(response.removedItems().get(0).itemId()).isEqualTo(item.getId());
        assertThat(response.removedItems().get(0).quantity()).isEqualTo(2);
        assertThat(response.removedItems().get(0).undoExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void detectsOutOfStockDuringUpdateAndSuggestsSimilarProducts() {
        CartItem item = addActiveItem(1);
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(0);
        UUID similarId = UUID.randomUUID();
        when(productClient.getSimilarProducts(productId, 4))
                .thenReturn(List.of(new ProductClient.SimilarProduct(similarId, "Toy bike", new BigDecimal("12.50"))));

        CartResponse response = cartService.changeQuantity(cart.getId(), item.getId(), 2);

        assertThat(response.items()).isEmpty();
        assertThat(response.removedItems()).hasSize(1);
        assertThat(response.outOfStockItems()).hasSize(1);
        assertThat(response.outOfStockItems().get(0).availableQuantity()).isZero();
        assertThat(response.outOfStockItems().get(0).suggestedProducts()).hasSize(1);
        assertThat(response.outOfStockItems().get(0).suggestedProducts().get(0).productId()).isEqualTo(similarId);
    }

    @Test
    void throwsCartItemNotFoundForUnknownItem() {
        assertThatThrownBy(() -> cartService.changeQuantity(cart.getId(), UUID.randomUUID(), 1))
                .isInstanceOf(CartItemNotFoundException.class);
    }

    @Test
    void restoresASoftRemovedLineWithinItsWindow() {
        CartItem item = addActiveItem(3);
        cartService.changeQuantity(cart.getId(), item.getId(), 0);
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(5);

        CartResponse response = cartService.restoreItem(cart.getId(), item.getId());

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).quantity()).isEqualTo(3);
    }

    @Test
    void restoreClampsToCurrentStockIfItHasDropped() {
        CartItem item = addActiveItem(3);
        cartService.changeQuantity(cart.getId(), item.getId(), 0);
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(1);

        CartResponse response = cartService.restoreItem(cart.getId(), item.getId());

        assertThat(response.items().get(0).quantity()).isEqualTo(1);
    }

    @Test
    void restoreRejectsWithInsufficientStockWhenStockIsStillZero() {
        CartItem item = addActiveItem(3);
        cartService.changeQuantity(cart.getId(), item.getId(), 0);
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(0);

        assertThatThrownBy(() -> cartService.restoreItem(cart.getId(), item.getId()))
                .isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void restoreAfterUndoWindowExpiredIsNotFound() {
        CartItem item = addActiveItem(3);
        item.softRemove(Instant.now().minus(2, ChronoUnit.HOURS));

        assertThatThrownBy(() -> cartService.restoreItem(cart.getId(), item.getId()))
                .isInstanceOf(CartItemNotFoundException.class);
    }
}
