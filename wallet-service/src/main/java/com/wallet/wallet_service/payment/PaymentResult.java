package com.wallet.wallet_service.payment;

public record PaymentResult(boolean success, String providerReference, String failureReason) {

    public static PaymentResult success(String providerReference) {
        return new PaymentResult(true, providerReference, null);
    }

    public static PaymentResult failed(String failureReason) {
        return new PaymentResult(false, null, failureReason);
    }
}