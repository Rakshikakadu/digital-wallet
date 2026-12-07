package com.wallet.wallet_service.events;

import java.math.BigDecimal;
import java.time.Instant;

public record TransferCompletedPayload(
        String referenceId,
        Long senderUserId,
        String senderName,
        Long recipientUserId,
        String recipientName,
        BigDecimal amount,
        String note,
        Instant completedAt
) {}