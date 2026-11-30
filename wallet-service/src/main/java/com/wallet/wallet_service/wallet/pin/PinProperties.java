package com.wallet.wallet_service.wallet.pin;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.wallet.pin")
public record PinProperties(
        @Min(1) int maxAttempts,
        @NotNull Duration lockDuration
) {}