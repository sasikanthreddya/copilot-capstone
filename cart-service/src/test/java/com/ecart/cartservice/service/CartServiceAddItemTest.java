package com.ecart.cartservice.service;

import com.ecart.cartservice.client.InventoryClient;
import com.ecart.cartservice.client.ProductClient;
import com.ecart.cartservice.domain.Cart;
import com.ecart.cartservice.dto.CartResponse;
import com.ecart.cartservice.exception.InsufficientStockException;
import com.ecart.cartservice.repository.CartRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceAddItemTest {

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
    }

    private void stubProduct() {
        when(productClient.getProduct(productId))
                .thenReturn(new ProductClient.ProductDetails(productId, "Toy car", new BigDecimal("9.99"), "USD"));
    }

    @Test
    void addsQuantityOneWhenProductNotAlreadyInCart() {
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(5);
        stubProduct();

        CartResponse response = cartService.addItem(cart.getId(), productId);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).quantity()).isEqualTo(1);
        assertThat(response.items().get(0).message()).isNull();
        assertThat(response.itemCount()).isEqualTo(1);
    }

    @Test
    void incrementsQuantityWhenProductAlreadyInCart() {
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(5);
        stubProduct();
        cartService.addItem(cart.getId(), productId);

        CartResponse response = cartService.addItem(cart.getId(), productId);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).quantity()).isEqualTo(2);
    }

    @Test
    void clampsToAvailableStockAndReturnsMessageInsteadOfFailing() {
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(1);
        stubProduct();
        cartService.addItem(cart.getId(), productId); // now at quantity 1 (the stock limit)

        CartResponse response = cartService.addItem(cart.getId(), productId); // would be 2, clamp to 1

        assertThat(response.items().get(0).quantity()).isEqualTo(1);
        assertThat(response.items().get(0).message()).contains("1");
    }

    @Test
    void rejectsWithInsufficientStockWhenNothingIsAvailable() {
        when(inventoryClient.getAvailableQuantity(productId)).thenReturn(0);

        assertThatThrownBy(() -> cartService.addItem(cart.getId(), productId))
                .isInstanceOf(InsufficientStockException.class);
    }
}
