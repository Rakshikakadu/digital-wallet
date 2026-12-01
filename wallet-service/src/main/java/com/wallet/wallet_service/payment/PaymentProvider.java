package com.wallet.wallet_service.payment;

public interface PaymentProvider {

    PaymentResult charge(PaymentRequest request);
}