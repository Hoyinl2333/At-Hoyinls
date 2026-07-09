package com.athoyinls.payment.api.dto;

import com.athoyinls.payment.model.PaymentStatus;

public record PaymentSummary(
        String paymentNo,
        PaymentStatus status
) {
}

