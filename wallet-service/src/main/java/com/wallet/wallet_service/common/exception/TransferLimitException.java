package com.wallet.wallet_service.common.exception;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

public class TransferLimitException extends ApiException {
    public TransferLimitException(BigDecimal min, BigDecimal max) {
        super(HttpStatus.BAD_REQUEST,
                "Transfer amount must be between ₹" + min.toPlainString() + " and ₹" + max.toPlainString());
    }
}