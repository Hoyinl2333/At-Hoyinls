package com.ho.hoecommerce.common.id;

import java.security.SecureRandom;

public final class NoGenerator {
    private static final SecureRandom random = new SecureRandom();
    private static final char[] alphabet = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

    private NoGenerator() {
    }

    public static String orderNo() {
        return "O" + randomToken(18);
    }

    public static String paymentNo() {
        return "P" + randomToken(18);
    }

    public static String shipmentNo() {
        return "S" + randomToken(18);
    }

    public static String trackingNo() {
        return "T" + randomToken(18);
    }

    private static String randomToken(int len) {
        char[] buf = new char[len];
        for (int i = 0; i < len; i++) {
            buf[i] = alphabet[random.nextInt(alphabet.length)];
        }
        return new String(buf);
    }
}

