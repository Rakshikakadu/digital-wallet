package com.wallet.wallet_service.user.dto;

import com.wallet.wallet_service.common.util.Masking;
import com.wallet.wallet_service.user.User;

public record PartyResponse(String name, String maskedEmail) {

    public static PartyResponse from(User user) {
        return new PartyResponse(user.getName(), Masking.maskEmail(user.getEmail()));
    }
}