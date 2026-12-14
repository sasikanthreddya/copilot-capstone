package com.ecart.cartservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final HttpServletRequest request = Mockito.mock(HttpServletRequest.class);

    @Test
    void mapsProductNotFoundTo404() {
        var response = handler.handleProductNotFound(new ProductNotFoundException(UUID.randomUUID()), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo("PRODUCT_NOT_FOUND");
    }

    @Test
    void mapsCartItemNotFoundTo404() {
        var response = handler.handleCartItemNotFound(new CartItemNotFoundException(UUID.randomUUID()), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo("CART_ITEM_NOT_FOUND");
    }

    @Test
    void mapsInsufficientStockTo409WithAvailableQuantityDetail() {
        var response = handler.handleInsufficientStock(new InsufficientStockException(0), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().code()).isEqualTo("INSUFFICIENT_STOCK");
        assertThat(response.getBody().details()).containsEntry("availableQuantity", 0);
    }

    @Test
    void mapsOptimisticLockingFailureTo409ConcurrentUpdate() {
        var response = handler.handleConcurrentUpdate(
                new OptimisticLockingFailureException("stale version"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().code()).isEqualTo("CONCURRENT_UPDATE");
    }
}
