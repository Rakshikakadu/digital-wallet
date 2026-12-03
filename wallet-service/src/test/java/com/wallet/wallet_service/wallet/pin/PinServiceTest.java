package com.wallet.wallet_service.wallet.pin;

import com.wallet.wallet_service.common.exception.InvalidPinException;
import com.wallet.wallet_service.common.exception.PinAlreadySetException;
import com.wallet.wallet_service.common.exception.PinLockedException;
import com.wallet.wallet_service.common.exception.PinPolicyViolationException;
import com.wallet.wallet_service.wallet.Wallet;
import com.wallet.wallet_service.wallet.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class PinServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long USER_WITHOUT_PIN = 2L;
    private static final String CORRECT_PIN = "4821";
    private static final String WRONG_PIN = "0000";
    private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");
    private static final PinProperties PROPERTIES = new PinProperties(3, Duration.ofMinutes(30));

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);   // low cost = fast tests

    @Mock
    private WalletRepository walletRepository;

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = new Wallet(USER_ID);
        wallet.updatePin(encoder.encode(CORRECT_PIN));
        lenient().when(walletRepository.findByUserId(USER_ID)).thenReturn(Optional.of(wallet));
        lenient().when(walletRepository.findByUserId(USER_WITHOUT_PIN)).thenReturn(Optional.of(new Wallet(USER_WITHOUT_PIN)));
    }

    private PinService serviceAt(Instant time) {
        return new PinService(walletRepository, encoder, PROPERTIES, Clock.fixed(time, ZoneOffset.UTC));
    }

    @Test
    void correctPin_passes() {
        assertThatCode(() -> serviceAt(NOW).verifyPin(USER_ID, CORRECT_PIN)).doesNotThrowAnyException();
    }

    @Test
    void wrongPins_countDown_thenLock() {
        PinService service = serviceAt(NOW);

        assertThatThrownBy(() -> service.verifyPin(USER_ID, WRONG_PIN))
                .isInstanceOf(InvalidPinException.class).hasMessageContaining("2 attempt");
        assertThatThrownBy(() -> service.verifyPin(USER_ID, WRONG_PIN))
                .isInstanceOf(InvalidPinException.class).hasMessageContaining("1 attempt");
        assertThatThrownBy(() -> service.verifyPin(USER_ID, WRONG_PIN))
                .isInstanceOf(PinLockedException.class);

        assertThat(wallet.isPinLocked(NOW)).isTrue();
    }

    @Test
    void lockedPin_rejectsEvenTheCorrectPin() {
        lockThePin();

        assertThatThrownBy(() -> serviceAt(NOW).verifyPin(USER_ID, CORRECT_PIN))
                .isInstanceOf(PinLockedException.class);
    }

    @Test
    void lockExpires_after30Minutes() {
        lockThePin();
        PinService thirtyOneMinutesLater = serviceAt(NOW.plus(Duration.ofMinutes(31)));

        assertThatCode(() -> thirtyOneMinutesLater.verifyPin(USER_ID, CORRECT_PIN)).doesNotThrowAnyException();
    }

    @Test
    void correctPin_resetsFailedAttempts() {
        PinService service = serviceAt(NOW);
        assertThatThrownBy(() -> service.verifyPin(USER_ID, WRONG_PIN)).isInstanceOf(InvalidPinException.class);

        service.verifyPin(USER_ID, CORRECT_PIN);

        assertThat(wallet.pinAttemptsRemaining(PROPERTIES.maxAttempts())).isEqualTo(3);
    }

    @Test
    void weakPins_areRejected() {
        PinService service = serviceAt(NOW);

        assertThatThrownBy(() -> service.setPin(USER_WITHOUT_PIN, "1234")).isInstanceOf(PinPolicyViolationException.class);
        assertThatThrownBy(() -> service.setPin(USER_WITHOUT_PIN, "7777")).isInstanceOf(PinPolicyViolationException.class);
        assertThatThrownBy(() -> service.setPin(USER_WITHOUT_PIN, "9876")).isInstanceOf(PinPolicyViolationException.class);
    }

    @Test
    void settingPinTwice_isRejected() {
        assertThatThrownBy(() -> serviceAt(NOW).setPin(USER_ID, "5927"))
                .isInstanceOf(PinAlreadySetException.class);
    }

    private void lockThePin() {
        for (int i = 0; i < PROPERTIES.maxAttempts(); i++) {
            wallet.recordFailedPinAttempt(NOW, PROPERTIES.maxAttempts(), PROPERTIES.lockDuration());
        }
    }
}