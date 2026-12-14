package com.ecart.cartservice.service;

import com.ecart.cartservice.client.InventoryClient;
import com.ecart.cartservice.client.ProductClient;
import com.ecart.cartservice.domain.Cart;
import com.ecart.cartservice.domain.CartItem;
import com.ecart.cartservice.dto.CartResponse;
import com.ecart.cartservice.exception.CartItemNotFoundException;
import com.ecart.cartservice.repository.CartRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceRemoveItemTest {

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
    void removesAnActiveItemAndUpdatesTotals() {
        CartItem item = addActiveItem(2);
        addActiveItem(1); // another line, must be unaffected

        CartResponse response = cartService.removeItem(cart.getId(), item.getId());

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).itemId()).isNotEqualTo(item.getId());
        assertThat(response.removedItems()).isEmpty();
        assertThat(response.outOfStockItems()).isEmpty();
    }

    @Test
    void removingTheOnlyItemLeavesAnEmptyCart() {
        CartItem item = addActiveItem(2);

        CartResponse response = cartService.removeItem(cart.getId(), item.getId());

        assertThat(response.items()).isEmpty();
        assertThat(response.total()).isEqualByComparingTo("0.00");
    }

    @Test
    void touchesTheCartSoAConcurrentWriteIsDetectable() throws InterruptedException {
        CartItem item = addActiveItem(2);
        Instant before = cart.getUpdatedAt();
        Thread.sleep(5); // guarantee a measurable gap; Instant.now() resolution can repeat within a tick

        cartService.removeItem(cart.getId(), item.getId());

        assertThat(cart.getUpdatedAt()).isAfter(before);
    }

    @Test
    void throwsCartItemNotFoundForUnknownItem() {
        assertThatThrownBy(() -> cartService.removeItem(cart.getId(), UUID.randomUUID()))
                .isInstanceOf(CartItemNotFoundException.class);
    }

    @Test
    void throwsCartItemNotFoundForAnAlreadySoftRemovedLine() {
        CartItem item = addActiveItem(2);
        item.softRemove(Instant.now());

        assertThatThrownBy(() -> cartService.removeItem(cart.getId(), item.getId()))
                .isInstanceOf(CartItemNotFoundException.class);
        assertThat(cart.findItemById(item.getId())).isNotNull();
    }
}
