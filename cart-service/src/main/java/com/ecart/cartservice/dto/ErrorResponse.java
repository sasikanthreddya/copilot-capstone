package com.ecart.cartservice.dto;

import java.util.Map;

/**
 * The error format shared by every ECART service (overview section 6).
 */
public record ErrorResponse(
        String code,
        String message,
        Map<String, Object> details,
        String correlationId
) {
}
