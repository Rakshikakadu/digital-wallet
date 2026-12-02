package com.wallet.wallet_service.transfer;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@Validated
@ConfigurationProperties(prefix = "app.wallet.transfer")
public record TransferProperties(
        @NotNull BigDecimal minAmount,
        @NotNull BigDecimal maxAmount,
        @NotNull BigDecimal dailyLimit
) {}