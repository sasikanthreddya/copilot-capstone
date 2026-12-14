package com.ecart.cartservice.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request body for POST /api/cart/items. The product page never lets the
 * shopper choose a quantity, so unlike the overview's original shape this
 * no longer carries one (ECART-2).
 */
public record AddCartItemRequest(@NotNull UUID productId) {
}
