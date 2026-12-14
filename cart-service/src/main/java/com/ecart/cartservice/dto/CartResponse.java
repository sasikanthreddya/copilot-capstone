package com.ecart.cartservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CartResponse(
        UUID cartId,
        List<CartItemResponse> items,
        int itemCount,
        BigDecimal total,
        String currency,
        Instant updatedAt,
        List<RemovedItemResponse> removedItems,
        List<OutOfStockItemResponse> outOfStockItems
) {
}
