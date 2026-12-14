package com.ecart.cartservice.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ecart.cartservice.domain.Cart;
import com.ecart.cartservice.repository.CartRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.util.Base64;
import java.util.UUID;

/**
 * Resolves which cart a request belongs to, from a JWT ("Authorization:
 * Bearer ...") or a guest cart token ("X-Guest-Cart-Token"), creating a
 * cart on first use - overview section 6 (guest carts).
 *
 * <p><b>Scope note:</b> this only reads the JWT's `sub` claim without
 * verifying its signature. Full OAuth2/JWT validation (Spring Security
 * resource server) is existing cross-cutting infrastructure per the
 * overview, not part of ECART-2's task list, and is assumed to run ahead
 * of this service (gateway + other stories) in the full system.
 */
@Component
public class CartIdentityResolver {

    private final CartRepository cartRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CartIdentityResolver(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    /**
     * Resolves (creating if needed) only the cart's id - not the entity
     * itself, which would be detached by the time CartService's own
     * transaction starts. CartService re-loads the cart by id as a managed
     * entity.
     */
    public ResolvedCart resolve(HttpServletRequest request) {
        String shopperId = extractShopperId(request);
        if (shopperId != null) {
            Cart cart = cartRepository.findByShopperId(shopperId)
                    .orElseGet(() -> cartRepository.save(Cart.newShopperCart(shopperId)));
            return new ResolvedCart(cart.getId(), null);
        }

        String guestTokenHeader = request.getHeader("X-Guest-Cart-Token");
        if (guestTokenHeader != null) {
            UUID guestToken = UUID.fromString(guestTokenHeader);
            Cart cart = cartRepository.findByGuestToken(guestToken)
                    .orElseGet(() -> cartRepository.save(Cart.newGuestCart()));
            return new ResolvedCart(cart.getId(), cart.getGuestToken());
        }

        Cart cart = cartRepository.save(Cart.newGuestCart());
        return new ResolvedCart(cart.getId(), cart.getGuestToken());
    }

    private String extractShopperId(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.substring("Bearer ".length());
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            return null;
        }
        try {
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            JsonNode payload = objectMapper.readTree(payloadBytes);
            JsonNode sub = payload.get("sub");
            return sub == null ? null : sub.asText();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * @param cartId        the cart's id; CartService loads it as a managed
     *                       entity within its own transaction.
     * @param guestToken    non-null only for a guest cart, so the response
     *                       can echo it back as X-Guest-Cart-Token.
     */
    public record ResolvedCart(UUID cartId, UUID guestToken) {
    }
}
