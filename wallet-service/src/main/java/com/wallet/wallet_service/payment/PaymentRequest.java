package com.wallet.wallet_service.payment;

import java.math.BigDecimal;

public record PaymentRequest(String referenceId, Long userId, BigDecimal amount) {}