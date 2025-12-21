package com.ho.hoecommerce.payment.api;

import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.payment.api.dto.CreatePaymentRequest;
import com.ho.hoecommerce.payment.api.dto.PaymentSummary;
import com.ho.hoecommerce.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/payments")
    public ResponseEntity<PaymentSummary> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatePaymentRequest request) {
        PaymentService.CreatePaymentResult result = paymentService.create(CurrentUser.from(jwt), request);
        if (result.created()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(result.payment());
        }
        return ResponseEntity.ok(result.payment());
    }

    @GetMapping("/payments/{paymentNo}")
    public PaymentSummary get(@AuthenticationPrincipal Jwt jwt, @PathVariable String paymentNo) {
        return paymentService.get(CurrentUser.from(jwt), paymentNo);
    }
}

