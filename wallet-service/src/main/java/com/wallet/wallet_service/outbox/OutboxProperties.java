package com.wallet.wallet_service.outbox;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.outbox")
public record OutboxProperties(
        @Min(1) int batchSize,
        @Min(1) int maxAttempts,
        @Min(100) long pollIntervalMs,
        @NotNull Duration sendTimeout
) {}