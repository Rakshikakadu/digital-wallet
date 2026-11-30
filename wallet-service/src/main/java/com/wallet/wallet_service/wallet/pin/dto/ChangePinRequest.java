package com.wallet.wallet_service.wallet.pin.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ChangePinRequest(

        @NotBlank(message = "Current PIN is required")
        @Pattern(regexp = "\\d{4}", message = "Current PIN must be exactly 4 digits")
        String currentPin,

        @NotBlank(message = "New PIN is required")
        @Pattern(regexp = "\\d{4}", message = "New PIN must be exactly 4 digits")
        String newPin,

        @NotBlank(message = "Confirm new PIN is required")
        String confirmNewPin
) {
    @AssertTrue(message = "New PINs do not match")
    public boolean isNewPinConfirmed() {
        return newPin != null && newPin.equals(confirmNewPin);
    }
}