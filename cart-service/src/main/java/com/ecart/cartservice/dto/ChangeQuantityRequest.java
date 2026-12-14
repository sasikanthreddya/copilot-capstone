package com.ecart.cartservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ChangeQuantityRequest(@NotNull @Min(0) Integer quantity) {
}
