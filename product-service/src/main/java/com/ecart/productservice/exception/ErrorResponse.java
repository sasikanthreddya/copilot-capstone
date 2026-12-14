package com.ecart.productservice.exception;

import java.util.Map;

public record ErrorResponse(String code, String message, Map<String, Object> details, String correlationId) {
}
