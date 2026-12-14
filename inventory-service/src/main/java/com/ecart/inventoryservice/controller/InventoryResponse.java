package com.ecart.inventoryservice.controller;

import java.util.UUID;

public record InventoryResponse(UUID productId, int availableQuantity) {
}
