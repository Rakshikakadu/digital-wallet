package com.wallet.wallet_service.transfer;

import com.wallet.wallet_service.security.AuthenticatedUser;
import com.wallet.wallet_service.transfer.dto.RecipientResponse;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class RecipientController {

    private final RecipientService recipientService;

    @GetMapping("/recipient")
    public RecipientResponse lookup(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address") String email) {
        return recipientService.lookup(user.userId(), email);
    }
}