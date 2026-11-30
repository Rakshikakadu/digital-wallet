package com.wallet.wallet_service.common.exception;
import org.springframework.http.HttpStatus;

public class InvalidPinException extends ApiException {
    public InvalidPinException(int attemptsRemaining) {
        super(HttpStatus.BAD_REQUEST, "Incorrect PIN. " + attemptsRemaining + " attempt(s) remaining.");
    }
}