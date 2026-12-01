package com.wallet.wallet_service.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "dummy", matchIfMissing = true)
public class DummyPaymentProvider implements PaymentProvider {

    private static final BigDecimal DECLINE_PAISE = new BigDecimal("0.99");

    @Override
    public PaymentResult charge(PaymentRequest request) {
        log.info("[DUMMY PAYMENT] ref={} user={} amount={}",
                request.referenceId(), request.userId(), request.amount());

        boolean shouldDecline = request.amount().remainder(BigDecimal.ONE).compareTo(DECLINE_PAISE) == 0;
        if (shouldDecline) {
            return PaymentResult.failed("Payment declined by bank (test)");
        }
        return PaymentResult.success("DUMMY-" + UUID.randomUUID());
    }
}