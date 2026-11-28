package com.wallet.wallet_service.common.exception;

import org.springframework.http.HttpStatus;

public class InsufficientBalanceException extends ApiException {

    public InsufficientBalanceException() {
        super(HttpStatus.BAD_REQUEST, "Insufficient wallet balance");
    }
}