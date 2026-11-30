package com.wallet.wallet_service.wallet.pin;

import com.wallet.wallet_service.security.AuthenticatedUser;
import com.wallet.wallet_service.wallet.pin.dto.ChangePinRequest;
import com.wallet.wallet_service.wallet.pin.dto.PinStatusResponse;
import com.wallet.wallet_service.wallet.pin.dto.SetPinRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet/pin")
@RequiredArgsConstructor
public class PinController {

    private final PinService pinService;

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPin(@AuthenticationPrincipal AuthenticatedUser user,
                       @Valid @RequestBody SetPinRequest request) {
        pinService.setPin(user.userId(), request.pin());
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePin(@AuthenticationPrincipal AuthenticatedUser user,
                          @Valid @RequestBody ChangePinRequest request) {
        pinService.changePin(user.userId(), request.currentPin(), request.newPin());
    }

    @GetMapping("/status")
    public PinStatusResponse status(@AuthenticationPrincipal AuthenticatedUser user) {
        return pinService.getStatus(user.userId());
    }
}