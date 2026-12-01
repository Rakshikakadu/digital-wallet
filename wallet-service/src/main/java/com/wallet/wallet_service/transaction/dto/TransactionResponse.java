package com.wallet.wallet_service.transaction.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.wallet.wallet_service.transaction.Transaction;
import com.wallet.wallet_service.transaction.TransactionStatus;
import com.wallet.wallet_service.transaction.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TransactionResponse(
        String referenceId,
        TransactionType type,
        TransactionStatus status,
        BigDecimal amount,
        String note,
        String failureReason,
        Instant createdAt,
        Instant completedAt
) {
    public static TransactionResponse from(Transaction tx) {
        return new TransactionResponse(tx.getReferenceId(), tx.getType(), tx.getStatus(), tx.getAmount(),
                tx.getNote(), tx.getFailureReason(), tx.getCreatedAt(), tx.getCompletedAt());
    }
}