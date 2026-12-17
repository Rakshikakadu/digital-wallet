package com.wallet.notification_service.events;

public final class WalletTopics {

    public static final String TRANSFER_COMPLETED = "wallet.transfer-completed";
    public static final String MONEY_ADDED = "wallet.money-added";

    public static final String DLT_SUFFIX = ".DLT";
    public static final String TRANSFER_COMPLETED_DLT = TRANSFER_COMPLETED + DLT_SUFFIX;
    public static final String MONEY_ADDED_DLT = MONEY_ADDED + DLT_SUFFIX;

    private WalletTopics() {}
}