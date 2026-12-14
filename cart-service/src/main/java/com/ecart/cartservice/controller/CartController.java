package com.ecart.cartservice.controller;

import com.ecart.cartservice.dto.AddCartItemRequest;
import com.ecart.cartservice.dto.CartResponse;
import com.ecart.cartservice.security.CartIdentityResolver;
import com.ecart.cartservice.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ECART-2: only POST /api/cart/items is implemented here. GET/PATCH/DELETE
 * on /api/cart are reused-without-change per architecture.md and are out
 * of this story's scope.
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

        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (resolved.guestToken() != null) {
            builder.header("X-Guest-Cart-Token", resolved.guestToken().toString());
        }
        return builder.body(response);
    }
}
