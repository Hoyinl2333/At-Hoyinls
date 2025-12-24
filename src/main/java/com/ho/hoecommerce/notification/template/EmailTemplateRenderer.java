package com.ho.hoecommerce.notification.template;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ho.hoecommerce.config.AppProperties;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class EmailTemplateRenderer {
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;

    public EmailTemplateRenderer(ObjectMapper objectMapper, AppProperties appProperties) {
        this.objectMapper = objectMapper;
        this.appProperties = appProperties;
    }

    public String render(String template, String payloadJson) {
        Map<String, Object> payload = parseAsMap(payloadJson);
        String templateKey = template == null ? "" : template.trim();

        return switch (templateKey) {
            case "order_shipped" -> renderOrderShipped(payload);
            case "payment_succeeded" -> renderPaymentSucceeded(payload);
            case "order_completed" -> renderOrderCompleted(payload);
            default -> renderGeneric(payload);
        };
    }

    private String renderOrderShipped(Map<String, Object> payload) {
        String orderNo = str(payload.get("orderNo"));
        String trackingNo = str(payload.get("trackingNo"));
        String carrier = str(payload.get("carrier"));

        return joinLines(
                "您的订单已发货",
                "",
                "订单号：" + safe(orderNo),
                carrier.isBlank() ? null : ("承运商：" + carrier),
                trackingNo.isBlank() ? null : ("物流单号：" + trackingNo),
                "",
                orderNo.isBlank() ? null : ("查看订单：" + orderUrl(orderNo)),
                "",
                "如非本人操作请忽略。"
        );
    }

    private String renderPaymentSucceeded(Map<String, Object> payload) {
        String orderNo = str(payload.get("orderNo"));
        String paymentNo = str(payload.get("paymentNo"));
        String payAmount = str(payload.get("payAmount"));

        return joinLines(
                "付款成功",
                "",
                "订单号：" + safe(orderNo),
                paymentNo.isBlank() ? null : ("支付单号：" + paymentNo),
                payAmount.isBlank() ? null : ("支付金额：" + payAmount),
                "",
                orderNo.isBlank() ? null : ("查看订单：" + orderUrl(orderNo)),
                "",
                "如非本人操作请忽略。"
        );
    }

    private String renderOrderCompleted(Map<String, Object> payload) {
        String orderNo = str(payload.get("orderNo"));
        return joinLines(
                "订单已完成",
                "",
                "订单号：" + safe(orderNo),
                "",
                orderNo.isBlank() ? null : ("查看订单：" + orderUrl(orderNo)),
                "",
                "感谢您的购买。"
        );
    }

    private String renderGeneric(Map<String, Object> payload) {
        if (payload == null || payload.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Object> e : payload.entrySet()) {
            if (e.getKey() == null || e.getKey().isBlank()) {
                continue;
            }
            sb.append(e.getKey()).append("：").append(str(e.getValue())).append("\n");
        }
        String orderNo = str(payload.get("orderNo"));
        if (!orderNo.isBlank()) {
            sb.append("\n").append("查看订单：").append(orderUrl(orderNo)).append("\n");
        }
        return sb.toString().trim();
    }

    private Map<String, Object> parseAsMap(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(payloadJson, new TypeReference<>() {
            });
        } catch (Exception ignored) {
            return Map.of("message", "（通知内容解析失败）");
        }
    }

    private String orderUrl(String orderNo) {
        String baseUrl = appProperties.publicBaseUrl();
        if (baseUrl == null) {
            baseUrl = "";
        }
        baseUrl = baseUrl.trim();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        String encodedNo = URLEncoder.encode(orderNo, StandardCharsets.UTF_8);
        return baseUrl + "/orders/" + encodedNo;
    }

    private static String joinLines(String... lines) {
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            if (line == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(line);
        }
        return sb.toString();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
