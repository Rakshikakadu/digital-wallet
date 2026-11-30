package com.wallet.wallet_service.common.exception;
import org.springframework.http.HttpStatus;
import java.time.Instant;

public class PinLockedException extends ApiException {
    public PinLockedException(Instant lockedUntil) {
        super(HttpStatus.LOCKED, "Too many wrong attempts. PIN is locked until " + lockedUntil);
    }
}