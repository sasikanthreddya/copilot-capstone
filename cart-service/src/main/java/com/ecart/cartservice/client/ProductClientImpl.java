package com.ecart.cartservice.client;

import com.ecart.cartservice.exception.ProductNotFoundException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;
import java.util.UUID;

@Component
class ProductClientImpl implements ProductClient {

    private record SimilarProductsResponse(List<SimilarProduct> products) {
    }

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

    @Override
    public List<SimilarProduct> getSimilarProducts(UUID productId, int limit) {
        try {
            SimilarProductsResponse response = webClient.get()
                    .uri("/api/products/{productId}/similar?limit={limit}", productId, limit)
                    .retrieve()
                    .bodyToMono(SimilarProductsResponse.class)
                    .block();
            return response == null ? List.of() : response.products();
        } catch (WebClientResponseException.NotFound e) {
            throw new ProductNotFoundException(productId);
        }
    }
}
