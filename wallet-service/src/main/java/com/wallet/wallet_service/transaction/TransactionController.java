package com.wallet.wallet_service.transaction;

import com.wallet.wallet_service.common.dto.PageResponse;
import com.wallet.wallet_service.security.AuthenticatedUser;
import com.wallet.wallet_service.transaction.dto.TransactionHistoryItem;
import com.wallet.wallet_service.transaction.dto.TransactionReceipt;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionHistoryService historyService;

    @GetMapping
    public PageResponse<TransactionHistoryItem> history(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) TransactionDirection direction,
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must be 0 or more") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "size must be at least 1")
            @Max(value = 50, message = "size must be at most 50") int size) {

        TransactionFilter filter = TransactionFilter.of(direction, status, from, to);
        return historyService.getHistory(user.userId(), filter, page, size);
    }

    @GetMapping("/{referenceId}")
    public TransactionReceipt receipt(@AuthenticationPrincipal AuthenticatedUser user,
                                      @PathVariable String referenceId) {
        return historyService.getReceipt(user.userId(), referenceId);
    }
}