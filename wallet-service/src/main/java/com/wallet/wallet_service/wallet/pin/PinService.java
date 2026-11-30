package com.wallet.wallet_service.wallet.pin;

import com.wallet.wallet_service.common.exception.*;
import com.wallet.wallet_service.wallet.Wallet;
import com.wallet.wallet_service.wallet.WalletRepository;
import com.wallet.wallet_service.wallet.pin.dto.PinStatusResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class PinService {

    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final PinProperties pinProperties;
    private final Clock clock;

    @Transactional
    public void setPin(Long userId, String pin) {
        Wallet wallet = findWallet(userId);
        if (wallet.hasPin()) {
            throw new PinAlreadySetException();
        }
        PinRules.requireStrong(pin);
        wallet.updatePin(passwordEncoder.encode(pin));
    }

    @Transactional(noRollbackFor = {InvalidPinException.class, PinLockedException.class})
    public void changePin(Long userId, String currentPin, String newPin) {
        Wallet wallet = findWallet(userId);
        checkPin(wallet, currentPin);

        if (currentPin.equals(newPin)) {
            throw new PinPolicyViolationException("New PIN must be different from the current PIN");
        }
        PinRules.requireStrong(newPin);
        wallet.updatePin(passwordEncoder.encode(newPin));
    }

    /**
     * Verifies the PIN for a payment.
     * Call this OUTSIDE any other transaction, so failed attempts are saved even when it throws.
     */
    @Transactional(noRollbackFor = {InvalidPinException.class, PinLockedException.class})
    public void verifyPin(Long userId, String rawPin) {
        checkPin(findWallet(userId), rawPin);
    }

    @Transactional(readOnly = true)
    public PinStatusResponse getStatus(Long userId) {
        Wallet wallet = findWallet(userId);
        boolean locked = wallet.isPinLocked(clock.instant());
        return new PinStatusResponse(
                wallet.hasPin(),
                locked,
                locked ? wallet.getPinLockedUntil() : null,
                wallet.pinAttemptsRemaining(pinProperties.maxAttempts()));
    }

    private void checkPin(Wallet wallet, String rawPin) {
        Instant now = clock.instant();

        if (!wallet.hasPin()) {
            throw new PinNotSetException();
        }
        if (wallet.isPinLocked(now)) {
            throw new PinLockedException(wallet.getPinLockedUntil());
        }
        if (!passwordEncoder.matches(rawPin, wallet.getPinHash())) {
            wallet.recordFailedPinAttempt(now, pinProperties.maxAttempts(), pinProperties.lockDuration());
            if (wallet.isPinLocked(now)) {
                throw new PinLockedException(wallet.getPinLockedUntil());
            }
            throw new InvalidPinException(wallet.pinAttemptsRemaining(pinProperties.maxAttempts()));
        }
        wallet.resetPinAttempts();
    }

    private Wallet findWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", userId));
    }
}