package com.wallet.wallet_service.wallet.dto;

import com.wallet.wallet_service.wallet.Wallet;

import java.math.BigDecimal;
import java.time.Instant;

public record WalletResponse(BigDecimal balance, String currency, boolean pinSet, Instant updatedAt) {

    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(wallet.getBalance(), "INR", wallet.hasPin(), wallet.getUpdatedAt());
    }
}