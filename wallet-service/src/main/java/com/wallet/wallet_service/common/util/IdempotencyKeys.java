package com.wallet.wallet_service.common.util;

import com.wallet.wallet_service.common.exception.InvalidRequestException;

public final class IdempotencyKeys {

    private static final int MAX_LENGTH = 100;

    private IdempotencyKeys() {}

    public static void validate(String key) {
        if (key == null || key.isBlank() || key.length() > MAX_LENGTH) {
            throw new InvalidRequestException("Idempotency-Key must be 1 to 100 characters");
        }
    }
}