package com.wallet.wallet_service.wallet;

import com.wallet.wallet_service.security.AuthenticatedUser;
import com.wallet.wallet_service.wallet.dto.AddMoneyRequest;
import com.wallet.wallet_service.wallet.dto.AddMoneyResponse;
import com.wallet.wallet_service.wallet.dto.WalletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final AddMoneyService addMoneyService;

    @GetMapping
    public WalletResponse getWallet(@AuthenticationPrincipal AuthenticatedUser user) {
        return walletService.getWallet(user.userId());
    }

    @PostMapping("/add-money")
    @ResponseStatus(HttpStatus.CREATED)
    public AddMoneyResponse addMoney(@AuthenticationPrincipal AuthenticatedUser user,
                                     @RequestHeader("Idempotency-Key") String idempotencyKey,
                                     @Valid @RequestBody AddMoneyRequest request) {
        return addMoneyService.addMoney(user.userId(), request.amount(), idempotencyKey);
    }
}