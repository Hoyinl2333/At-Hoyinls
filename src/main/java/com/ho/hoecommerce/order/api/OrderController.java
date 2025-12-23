package com.ho.hoecommerce.order.api;

import com.ho.hoecommerce.common.api.ApiResponse;
import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.common.trace.TraceIdContext;
import com.ho.hoecommerce.order.api.dto.CreateOrderRequest;
import com.ho.hoecommerce.order.api.dto.OrderDetail;
import com.ho.hoecommerce.order.api.dto.OrderSummary;
import com.ho.hoecommerce.order.api.dto.PageOrderSummary;
import com.ho.hoecommerce.order.model.OrderStatus;
import com.ho.hoecommerce.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders")
    public ResponseEntity<OrderSummary> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        OrderService.CreateOrderResult result = orderService.createFromCart(CurrentUser.from(jwt), idempotencyKey, request);
        if (result.created()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(result.order());
        }
        return ResponseEntity.ok(result.order());
    }

    @GetMapping("/orders")
    public PageOrderSummary list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) OrderStatus status
    ) {
        return orderService.listMyOrders(CurrentUser.from(jwt), page, size, status);
    }

    @GetMapping("/orders/{orderNo}")
    public OrderDetail detail(@AuthenticationPrincipal Jwt jwt, @PathVariable String orderNo) {
        return orderService.getMyOrderDetail(CurrentUser.from(jwt), orderNo);
    }

    @PostMapping("/orders/{orderNo}/cancel")
    public ApiResponse<Void> cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable String orderNo) {
        orderService.cancelMyOrder(CurrentUser.from(jwt), orderNo);
        return ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null);
    }

    @PostMapping("/orders/{orderNo}/confirm-receipt")
    public ApiResponse<Void> confirmReceipt(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String orderNo,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey
    ) {
        orderService.confirmReceipt(CurrentUser.from(jwt), orderNo, idempotencyKey);
        return ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null);
    }
}
