package com.ho.hoecommerce.payment.api.dto;

import com.ho.hoecommerce.payment.model.PaymentStatus;

public record PaymentSummary(
        String paymentNo,
        PaymentStatus status
) {
}

