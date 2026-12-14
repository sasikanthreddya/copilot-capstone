package com.ecart.productservice.controller;

import java.util.List;

public record SimilarProductsResponse(List<SimilarProductItem> products) {
}
