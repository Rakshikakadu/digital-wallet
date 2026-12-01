package com.wallet.wallet_service.common.exception;

import org.springframework.http.HttpStatus;

public class IdempotencyKeyConflictException extends ApiException {
    public IdempotencyKeyConflictException() {
        super(HttpStatus.CONFLICT, "This Idempotency-Key was already used for a different request");
    }
}