package com.wallet.wallet_service.transfer.dto;

import com.wallet.wallet_service.common.util.Masking;
import com.wallet.wallet_service.user.User;

public record RecipientResponse(String name, String maskedEmail) {

    public static RecipientResponse from(User user) {
        return new RecipientResponse(user.getName(), Masking.maskEmail(user.getEmail()));
    }
}