package com.ecart.cartservice.controller;

import com.ecart.cartservice.dto.AddCartItemRequest;
import com.ecart.cartservice.dto.CartResponse;
import com.ecart.cartservice.dto.ChangeQuantityRequest;
import com.ecart.cartservice.security.CartIdentityResolver;
import com.ecart.cartservice.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * ECART-2: POST /api/cart/items. ECART-3: PATCH /api/cart/items/{itemId}
 * and POST /api/cart/items/{itemId}/restore. ECART-4: DELETE
 * /api/cart/items/{itemId}. GET /api/cart is documented in
 * docs/architecture-overview.md but not yet implemented by any story.
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;
    private final CartIdentityResolver cartIdentityResolver;

    public CartController(CartService cartService, CartIdentityResolver cartIdentityResolver) {
        this.cartService = cartService;
        this.cartIdentityResolver = cartIdentityResolver;
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request,
                                                 HttpServletRequest httpRequest) {
        CartIdentityResolver.ResolvedCart resolved = cartIdentityResolver.resolve(httpRequest);
        CartResponse response = cartService.addItem(resolved.cartId(), request.productId());
        return withGuestTokenHeader(resolved, response);
    }

    @PatchMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> changeQuantity(@PathVariable UUID itemId,
                                                        @Valid @RequestBody ChangeQuantityRequest request,
                                                        HttpServletRequest httpRequest) {
        CartIdentityResolver.ResolvedCart resolved = cartIdentityResolver.resolve(httpRequest);
        CartResponse response = cartService.changeQuantity(resolved.cartId(), itemId, request.quantity());
        return withGuestTokenHeader(resolved, response);
    }

    @PostMapping("/items/{itemId}/restore")
    public ResponseEntity<CartResponse> restoreItem(@PathVariable UUID itemId, HttpServletRequest httpRequest) {
        CartIdentityResolver.ResolvedCart resolved = cartIdentityResolver.resolve(httpRequest);
        CartResponse response = cartService.restoreItem(resolved.cartId(), itemId);
        return withGuestTokenHeader(resolved, response);
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> removeItem(@PathVariable UUID itemId, HttpServletRequest httpRequest) {
        CartIdentityResolver.ResolvedCart resolved = cartIdentityResolver.resolve(httpRequest);
        CartResponse response = cartService.removeItem(resolved.cartId(), itemId);
        return withGuestTokenHeader(resolved, response);
    }

    private ResponseEntity<CartResponse> withGuestTokenHeader(CartIdentityResolver.ResolvedCart resolved,
                                                               CartResponse response) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (resolved.guestToken() != null) {
            builder.header("X-Guest-Cart-Token", resolved.guestToken().toString());
        }
        return builder.body(response);
    }
}
