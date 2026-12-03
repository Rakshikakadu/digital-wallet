package com.wallet.wallet_service.transaction.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.wallet.wallet_service.transaction.*;
import com.wallet.wallet_service.user.dto.PartyResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TransactionHistoryItem(
        String referenceId,
        TransactionType type,
        TransactionDirection direction,
        TransactionStatus status,
        BigDecimal amount,
        PartyResponse counterparty,
        String note,
        String failureReason,
        Instant createdAt
) {
    public static TransactionHistoryItem of(Transaction tx, Long myWalletId, Map<Long, PartyResponse> parties) {
        TransactionDirection direction = tx.directionFor(myWalletId);
        Long counterpartyWalletId = switch (direction) {
            case SENT -> tx.getToWalletId();
            case RECEIVED -> tx.getFromWalletId();
            case ADDED -> null;
        };
        PartyResponse counterparty = counterpartyWalletId == null ? null : parties.get(counterpartyWalletId);

        return new TransactionHistoryItem(tx.getReferenceId(), tx.getType(), direction, tx.getStatus(),
                tx.getAmount(), counterparty, tx.getNote(), tx.getFailureReason(), tx.getCreatedAt());
    }
}