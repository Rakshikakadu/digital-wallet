package com.wallet.wallet_service.common.exception;

import org.springframework.http.HttpStatus;

public class RecipientNotFoundException extends ApiException {
    public RecipientNotFoundException(String email) {
        super(HttpStatus.NOT_FOUND, "No wallet user found with email: " + email);
    }
}