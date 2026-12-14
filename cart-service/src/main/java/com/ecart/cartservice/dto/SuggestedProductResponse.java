package com.ecart.cartservice.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SuggestedProductResponse(UUID productId, String name, BigDecimal unitPrice) {
}
