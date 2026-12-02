package com.wallet.wallet_service.transfer;

import com.wallet.wallet_service.security.AuthenticatedUser;
import com.wallet.wallet_service.transfer.dto.TransferRequest;
import com.wallet.wallet_service.transfer.dto.TransferResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransferResponse transfer(@AuthenticationPrincipal AuthenticatedUser user,
                                     @RequestHeader("Idempotency-Key") String idempotencyKey,
                                     @Valid @RequestBody TransferRequest request) {
        return transferService.transfer(user.userId(), request, idempotencyKey);
    }
}