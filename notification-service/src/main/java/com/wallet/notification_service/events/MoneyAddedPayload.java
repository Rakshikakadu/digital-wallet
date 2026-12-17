package com.wallet.notification_service.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MoneyAddedPayload(String referenceId, Long userId, BigDecimal amount, Instant completedAt) {}