package com.wallet.wallet_service.transaction;

import com.wallet.wallet_service.common.exception.InvalidRequestException;
import com.wallet.wallet_service.common.util.BusinessTime;

import java.time.Instant;
import java.time.LocalDate;

public record TransactionFilter(
        TransactionDirection direction,
        TransactionStatus status,
        Instant fromInclusive,
        Instant toExclusive
) {
    public static TransactionFilter of(TransactionDirection direction, TransactionStatus status,
                                       LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException("'from' date must be on or before 'to' date");
        }
        return new TransactionFilter(
                direction,
                status,
                from == null ? null : BusinessTime.startOfDay(from),
                to == null ? null : BusinessTime.startOfDay(to.plusDays(1)));
    }
}