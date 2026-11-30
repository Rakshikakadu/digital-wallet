package com.wallet.wallet_service.wallet.pin.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SetPinRequest(

        @NotBlank(message = "PIN is required")
        @Pattern(regexp = "\\d{4}", message = "PIN must be exactly 4 digits")
        String pin,

        @NotBlank(message = "Confirm PIN is required")
        String confirmPin
) {
    @AssertTrue(message = "PINs do not match")
    public boolean isPinConfirmed() {
        return pin != null && pin.equals(confirmPin);
    }
}