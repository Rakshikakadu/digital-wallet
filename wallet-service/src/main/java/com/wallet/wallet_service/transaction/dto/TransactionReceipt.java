package com.wallet.wallet_service.transaction.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.wallet.wallet_service.transaction.Transaction;
import com.wallet.wallet_service.transaction.TransactionStatus;
import com.wallet.wallet_service.transaction.TransactionType;
import com.wallet.wallet_service.user.dto.PartyResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TransactionReceipt(
        String referenceId,
        TransactionType type,
        TransactionStatus status,
        BigDecimal amount,
        PartyResponse from,
        PartyResponse to,
        String note,
        String failureReason,
        String paymentReference,
        Instant createdAt,
        Instant completedAt
) {
    public static TransactionReceipt of(Transaction tx, Map<Long, PartyResponse> parties) {
        return new TransactionReceipt(
                tx.getReferenceId(), tx.getType(), tx.getStatus(), tx.getAmount(),
                tx.getFromWalletId() == null ? null : parties.get(tx.getFromWalletId()),
                parties.get(tx.getToWalletId()),
                tx.getNote(), tx.getFailureReason(), tx.getExternalReference(),
                tx.getCreatedAt(), tx.getCompletedAt());
    }
}