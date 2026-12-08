package com.wallet.wallet_service.wallet.dto;

import com.wallet.wallet_service.transaction.Transaction;
import com.wallet.wallet_service.transaction.dto.TransactionResponse;

import java.math.BigDecimal;

public record AddMoneyResponse(TransactionResponse transaction, BigDecimal walletBalance) {

    public static AddMoneyResponse of(Transaction tx, BigDecimal walletBalance) {
        return new AddMoneyResponse(TransactionResponse.from(tx), walletBalance);
    }
}