package com.wallet.wallet_service.outbox;

public enum OutboxStatus {
    PENDING,
    PUBLISHED,
    FAILED
}