package com.ecart.cartservice.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * ECART-3 FR-9: a line the request just soft-removed (quantity set to 0,
 * or found out of stock), offered for undo within its 1-hour window.
 */
public record RemovedItemResponse(
        UUID itemId,
        UUID productId,
        String name,
        int quantity,
        Instant undoExpiresAt
) {
}
