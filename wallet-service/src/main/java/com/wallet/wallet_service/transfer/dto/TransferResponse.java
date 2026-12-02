package com.wallet.wallet_service.transfer.dto;

import com.wallet.wallet_service.transaction.Transaction;
import com.wallet.wallet_service.transaction.dto.TransactionResponse;

import java.math.BigDecimal;

public record TransferResponse(TransactionResponse transaction, RecipientResponse recipient, BigDecimal balanceAfter) {

    public static TransferResponse of(Transaction tx, RecipientResponse recipient, BigDecimal balanceAfter) {
        return new TransferResponse(TransactionResponse.from(tx), recipient, balanceAfter);
    }
}