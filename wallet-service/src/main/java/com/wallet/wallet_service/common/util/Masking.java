package com.wallet.wallet_service.common.util;

public final class Masking {

    private static final String MASK = "***";

    private Masking() {}

    public static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 0) {
            return MASK;
        }
        String local = email.substring(0, at);
        String visible = local.length() <= 2 ? local.substring(0, 1) : local.substring(0, 2);
        return visible + MASK + email.substring(at);
    }
}