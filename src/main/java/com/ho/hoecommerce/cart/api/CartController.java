package com.ho.hoecommerce.cart.api;

import com.ho.hoecommerce.cart.api.dto.AddCartItemRequest;
import com.ho.hoecommerce.cart.api.dto.CartResponse;
import com.ho.hoecommerce.cart.api.dto.UpdateCartItemRequest;
import com.ho.hoecommerce.cart.service.CartService;
import com.ho.hoecommerce.common.api.ApiResponse;
import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.common.trace.TraceIdContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CartController {
    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/cart")
    public CartResponse getCart(@AuthenticationPrincipal Jwt jwt) {
        return cartService.getCart(CurrentUser.from(jwt));
    }

    @PostMapping("/cart/items")
    public ResponseEntity<ApiResponse<Void>> add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddCartItemRequest request) {
        cartService.add(CurrentUser.from(jwt), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null));
    }

    @PutMapping("/cart/items/{productId}")
    public ApiResponse<Void> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable long productId,
            @Valid @RequestBody UpdateCartItemRequest request
    ) {
        cartService.update(CurrentUser.from(jwt), productId, request);
        return ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null);
    }

    @DeleteMapping("/cart/items/{productId}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long productId) {
        cartService.delete(CurrentUser.from(jwt), productId);
        return ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null);
    }
}

