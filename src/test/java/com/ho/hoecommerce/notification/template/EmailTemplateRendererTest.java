package com.ho.hoecommerce.notification.template;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ho.hoecommerce.config.AppProperties;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EmailTemplateRendererTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void render_orderShipped_containsOrderNoAndLink() throws Exception {
        EmailTemplateRenderer renderer = new EmailTemplateRenderer(objectMapper, new AppProperties("http://demo.example.com"));
        String payloadJson = objectMapper.writeValueAsString(Map.of("orderNo", "O123", "trackingNo", "T456"));

        String text = renderer.render("order_shipped", payloadJson);

        assertTrue(text.contains("订单号：O123"));
        assertTrue(text.contains("物流单号：T456"));
        assertTrue(text.contains("http://demo.example.com/orders/O123"));
    }

    @Test
    void render_paymentSucceeded_containsOrderNoAndPaymentNoAndLink() throws Exception {
        EmailTemplateRenderer renderer = new EmailTemplateRenderer(objectMapper, new AppProperties("http://demo.example.com/"));
        String payloadJson = objectMapper.writeValueAsString(Map.of("orderNo", "O123", "paymentNo", "P789"));

        String text = renderer.render("payment_succeeded", payloadJson);

        assertTrue(text.contains("订单号：O123"));
        assertTrue(text.contains("支付单号：P789"));
        assertTrue(text.contains("http://demo.example.com/orders/O123"));
    }
}

