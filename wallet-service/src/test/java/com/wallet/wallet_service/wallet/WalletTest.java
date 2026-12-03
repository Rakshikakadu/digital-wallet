package com.wallet.wallet_service.wallet;

import com.wallet.wallet_service.common.exception.InsufficientBalanceException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletTest {

    private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");
    private static final int MAX_ATTEMPTS = 3;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(30);

    @Test
    void credit_increasesBalance() {
        Wallet wallet = new Wallet(1L);

        wallet.credit(new BigDecimal("500.00"));

        assertThat(wallet.getBalance()).isEqualByComparingTo("500.00");
    }

    @Test
    void debit_decreasesBalance() {
        Wallet wallet = new Wallet(1L);
        wallet.credit(new BigDecimal("500.00"));

        wallet.debit(new BigDecimal("200.00"));

        assertThat(wallet.getBalance()).isEqualByComparingTo("300.00");
    }

    @Test
    void debit_moreThanBalance_throws_andBalanceIsUnchanged() {
        Wallet wallet = new Wallet(1L);
        wallet.credit(new BigDecimal("100.00"));

        assertThatThrownBy(() -> wallet.debit(new BigDecimal("100.01")))
                .isInstanceOf(InsufficientBalanceException.class);
        assertThat(wallet.getBalance()).isEqualByComparingTo("100.00");
    }

    @Test
    void zeroOrNegativeAmounts_areRejected() {
        Wallet wallet = new Wallet(1L);

        assertThatThrownBy(() -> wallet.credit(BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> wallet.credit(new BigDecimal("-5"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> wallet.debit(new BigDecimal("-5"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void thirdFailedPinAttempt_locksTheWallet() {
        Wallet wallet = new Wallet(1L);

        wallet.recordFailedPinAttempt(NOW, MAX_ATTEMPTS, LOCK_DURATION);
        wallet.recordFailedPinAttempt(NOW, MAX_ATTEMPTS, LOCK_DURATION);
        assertThat(wallet.isPinLocked(NOW)).isFalse();

        wallet.recordFailedPinAttempt(NOW, MAX_ATTEMPTS, LOCK_DURATION);
        assertThat(wallet.isPinLocked(NOW)).isTrue();
    }

    @Test
    void pinLock_expiresAutomatically_afterLockDuration() {
        Wallet wallet = new Wallet(1L);
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            wallet.recordFailedPinAttempt(NOW, MAX_ATTEMPTS, LOCK_DURATION);
        }

        assertThat(wallet.isPinLocked(NOW.plus(Duration.ofMinutes(29)))).isTrue();
        assertThat(wallet.isPinLocked(NOW.plus(Duration.ofMinutes(30)))).isFalse();
    }
}