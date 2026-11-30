package com.wallet.wallet_service.wallet.pin;

import com.wallet.wallet_service.common.exception.PinPolicyViolationException;

final class PinRules {

    private static final String ASCENDING = "0123456789";
    private static final String DESCENDING = "9876543210";

    private PinRules() {}

    static void requireStrong(String pin) {
        if (pin.chars().distinct().count() == 1) {
            throw new PinPolicyViolationException("PIN cannot use the same digit 4 times");
        }
        if (ASCENDING.contains(pin) || DESCENDING.contains(pin)) {
            throw new PinPolicyViolationException("PIN cannot be a sequence like 1234 or 4321");
        }
    }
}