package com.wallet.wallet_service.common.exception;
import org.springframework.http.HttpStatus;

public class PinAlreadySetException extends ApiException {
    public PinAlreadySetException() {
        super(HttpStatus.CONFLICT, "Wallet PIN is already set. Use change PIN instead.");
    }
}