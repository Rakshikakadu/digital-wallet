package com.wallet.notification_service.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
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