package com.wallet.wallet_service.common.exception;

import org.springframework.http.HttpStatus;

public class AuthenticationRequiredException extends ApiException {

    public AuthenticationRequiredException() {
        super(HttpStatus.UNAUTHORIZED, "Authentication is required to access this resource");
    }
}