package com.ecart.cartservice.dto;

import java.util.List;
import java.util.UUID;

/**
 * ECART-3 FR-10: a line whose availableQuantity was found to be 0 during
 * this update; also appears in {@code removedItems} with the same
 * {@code undoExpiresAt} (it is soft-removed the same way).
 */
public record OutOfStockItemResponse(
        UUID itemId,
        UUID productId,
        String name,
        int availableQuantity,
        String message,
        List<SuggestedProductResponse> suggestedProducts
) {
}
