package com.wallet.wallet_service.transfer.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TransferRequest(

        @NotBlank(message = "Recipient email is required")
        @Email(message = "Enter a valid recipient email")
        String recipientEmail,

        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be greater than zero")
        @Digits(integer = 13, fraction = 2, message = "Amount can have at most 2 decimal places")
        BigDecimal amount,

        @Size(max = 100, message = "Note must be at most 100 characters")
        String note,

        @NotBlank(message = "PIN is required")
        @Pattern(regexp = "\\d{4}", message = "PIN must be exactly 4 digits")
        String pin
) {
    public TransferRequest {
        recipientEmail = recipientEmail == null ? null : recipientEmail.trim().toLowerCase();
        note = (note == null || note.isBlank()) ? null : note.trim();
    }
}