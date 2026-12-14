package com.ecart.cartservice.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * {@code message} is new for ECART-2: present only on the item whose
 * quantity was just clamped to availableQuantity; absent otherwise.
 */
public record CartItemResponse(
        UUID itemId,
        UUID productId,
        String name,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal,
        int availableQuantity,
        String message
) {
}
