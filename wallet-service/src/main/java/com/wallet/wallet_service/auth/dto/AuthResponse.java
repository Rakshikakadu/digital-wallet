package com.wallet.wallet_service.auth.dto;

import com.wallet.wallet_service.user.dto.UserResponse;

public record AuthResponse(String accessToken, String tokenType, UserResponse user) {

    public static AuthResponse bearer(String accessToken, UserResponse user) {
        return new AuthResponse(accessToken, "Bearer", user);
    }
}
