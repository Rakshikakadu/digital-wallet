package com.wallet.wallet_service.events;

import java.math.BigDecimal;
import java.time.Instant;

public record MoneyAddedPayload(
        String referenceId,
        Long userId,
        BigDecimal amount,
        Instant completedAt
) {}