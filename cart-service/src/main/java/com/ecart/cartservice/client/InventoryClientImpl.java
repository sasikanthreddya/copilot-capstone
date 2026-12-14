package com.ecart.cartservice.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.UUID;

@Component
class InventoryClientImpl implements InventoryClient {

    private record AvailabilityResponse(UUID productId, int availableQuantity) {
    }

    private final WebClient webClient;

    InventoryClientImpl(@Qualifier("inventoryWebClient") WebClient inventoryWebClient) {
        this.webClient = inventoryWebClient;
    }

    @Override
    public int getAvailableQuantity(UUID productId) {
        AvailabilityResponse response = webClient.get()
                .uri("/api/inventory/{productId}", productId)
                .retrieve()
                .bodyToMono(AvailabilityResponse.class)
                .block();
        return response == null ? 0 : response.availableQuantity();
    }
}
