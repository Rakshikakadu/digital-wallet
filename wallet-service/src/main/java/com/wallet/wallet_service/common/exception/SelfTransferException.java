package com.wallet.wallet_service.common.exception;

import org.springframework.http.HttpStatus;

public class SelfTransferException extends ApiException {
    public SelfTransferException() {
        super(HttpStatus.BAD_REQUEST, "You cannot send money to yourself");
    }
}