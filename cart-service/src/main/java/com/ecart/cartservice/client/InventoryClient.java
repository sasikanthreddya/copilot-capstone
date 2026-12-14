package com.ecart.cartservice.client;

import java.util.UUID;

/**
 * Reused read API: GET /api/inventory/{productId} (overview section 4).
 * CartService is the only consumer here.
 */
public interface InventoryClient {

    int getAvailableQuantity(UUID productId);
}
