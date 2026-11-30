package com.wallet.wallet_service.common.exception;
import org.springframework.http.HttpStatus;

public class PinNotSetException extends ApiException {
    public PinNotSetException() {
        super(HttpStatus.BAD_REQUEST, "Set your wallet PIN before making payments");
    }
}