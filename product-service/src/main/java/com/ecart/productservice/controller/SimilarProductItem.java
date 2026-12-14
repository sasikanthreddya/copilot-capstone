package com.ecart.productservice.controller;

import java.math.BigDecimal;
import java.util.UUID;

public record SimilarProductItem(UUID productId, String name, BigDecimal unitPrice) {
}
