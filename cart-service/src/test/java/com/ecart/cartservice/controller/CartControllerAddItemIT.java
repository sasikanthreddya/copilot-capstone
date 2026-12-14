package com.ecart.cartservice.controller;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CartControllerAddItemIT {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("toolshop_clone");

    static WireMockServer wireMock = new WireMockServer(0);

    @BeforeAll
    static void startWireMock() {
        wireMock.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMock.stop();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("inventory-service.base-url", () -> "http://localhost:" + wireMock.port());
        registry.add("product-service.base-url", () -> "http://localhost:" + wireMock.port());
    }

    @Autowired
    private TestRestTemplate restTemplate;

    private final UUID productId = UUID.randomUUID();

    @BeforeEach
    void resetStubs() {
        wireMock.resetAll();
    }

    private void stubInventory(int availableQuantity) {
        wireMock.stubFor(get(urlEqualTo("/api/inventory/" + productId))
                .willReturn(okJson("{\"productId\":\"" + productId + "\",\"availableQuantity\":" + availableQuantity + "}")));
    }

    private void stubProduct() {
        wireMock.stubFor(get(urlEqualTo("/api/products/" + productId))
                .willReturn(okJson("{\"productId\":\"" + productId + "\",\"name\":\"Toy car\",\"unitPrice\":9.99,\"currency\":\"USD\"}")));
    }

    @Test
    void addToCartSucceedsAndReturnsGuestToken() {
        stubInventory(5);
        stubProduct();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> request = new HttpEntity<>("{\"productId\":\"" + productId + "\"}", headers);

        ResponseEntity<String> response = restTemplate.postForEntity("/api/cart/items", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get("X-Guest-Cart-Token")).isNotNull();
        assertThat(response.getBody()).contains("\"quantity\":1");
    }

    @Test
    void addToCartReturns409WhenNothingIsAvailable() {
        stubInventory(0);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> request = new HttpEntity<>("{\"productId\":\"" + productId + "\"}", headers);

        ResponseEntity<String> response = restTemplate.postForEntity("/api/cart/items", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).contains("INSUFFICIENT_STOCK");
    }
}
