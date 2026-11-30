package com.wallet.wallet_service.common.exception;
import org.springframework.http.HttpStatus;

public class PinPolicyViolationException extends ApiException {
    public PinPolicyViolationException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}