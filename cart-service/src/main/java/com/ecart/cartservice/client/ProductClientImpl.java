package com.ecart.cartservice.client;

import com.ecart.cartservice.exception.ProductNotFoundException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.UUID;

@Component
class ProductClientImpl implements ProductClient {

    private final WebClient webClient;

    ProductClientImpl(@Qualifier("productWebClient") WebClient productWebClient) {
        this.webClient = productWebClient;
    }

    @Override
    public ProductDetails getProduct(UUID productId) {
        try {
            return webClient.get()
                    .uri("/api/products/{productId}", productId)
                    .retrieve()
                    .bodyToMono(ProductDetails.class)
                    .block();
        } catch (WebClientResponseException.NotFound e) {
            throw new ProductNotFoundException(productId);
        }
    }
}
