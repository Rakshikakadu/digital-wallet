package com.wallet.wallet_service.wallet.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AddMoneyRequest(

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Minimum amount is ₹1")
        @DecimalMax(value = "50000.00", message = "Maximum amount per top-up is ₹50,000")
        @Digits(integer = 5, fraction = 2, message = "Amount can have at most 2 decimal places")
        BigDecimal amount
) {}