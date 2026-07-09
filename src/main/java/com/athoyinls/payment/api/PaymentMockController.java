package com.athoyinls.payment.api;

import com.athoyinls.common.security.CurrentUser;
import com.athoyinls.payment.api.dto.PaymentSummary;
import com.athoyinls.payment.service.PaymentService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile({"dev", "demo"})
@ConditionalOnProperty(prefix = "app.mock", name = "enabled", havingValue = "true")
@RequestMapping("/api/v1")
public class PaymentMockController {
    private final PaymentService paymentService;

    public PaymentMockController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/payments/{paymentNo}/mock-confirm")
    public PaymentSummary mockConfirm(@AuthenticationPrincipal Jwt jwt, @PathVariable String paymentNo) {
        return paymentService.mockConfirm(CurrentUser.from(jwt), paymentNo);
    }
}
