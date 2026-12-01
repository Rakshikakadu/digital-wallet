package com.wallet.wallet_service.wallet;

import com.wallet.wallet_service.common.exception.ResourceNotFoundException;
import com.wallet.wallet_service.wallet.dto.WalletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;

    @Transactional(readOnly = true)
    public WalletResponse getWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .map(WalletResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", userId));
    }
}