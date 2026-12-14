package com.ecart.productservice.controller;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(UUID productId, String name, BigDecimal unitPrice, String currency) {
}
