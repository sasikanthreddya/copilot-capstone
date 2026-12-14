package com.ecart.inventoryservice.controller;

import com.ecart.inventoryservice.domain.Inventory;
import com.ecart.inventoryservice.repository.InventoryRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryRepository inventoryRepository;

    public InventoryController(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @GetMapping("/{productId}")
    public InventoryResponse getInventory(@PathVariable UUID productId) {
        // A product with no inventory record yet is treated as zero stock,
        // rather than 404, since CartService needs a quantity to clamp against.
        int availableQuantity = inventoryRepository.findById(productId)
                .map(Inventory::getAvailableQuantity)
                .orElse(0);
        return new InventoryResponse(productId, availableQuantity);
    }
}
