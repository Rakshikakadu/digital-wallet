package com.wallet.wallet_service.transfer;

import com.wallet.wallet_service.common.exception.IdempotencyKeyConflictException;
import com.wallet.wallet_service.common.exception.InvalidPinException;
import com.wallet.wallet_service.common.exception.TransferLimitException;
import com.wallet.wallet_service.events.WalletEventPublisher;
import com.wallet.wallet_service.ledger.LedgerEntry;
import com.wallet.wallet_service.ledger.LedgerEntryRepository;
import com.wallet.wallet_service.support.TestEntities;
import com.wallet.wallet_service.transaction.ReferenceIdGenerator;
import com.wallet.wallet_service.transaction.Transaction;
import com.wallet.wallet_service.transaction.TransactionRepository;
import com.wallet.wallet_service.transaction.TransactionStatus;
import com.wallet.wallet_service.transfer.dto.TransferRequest;
import com.wallet.wallet_service.transfer.dto.TransferResponse;
import com.wallet.wallet_service.user.User;
import com.wallet.wallet_service.wallet.Wallet;
import com.wallet.wallet_service.wallet.WalletRepository;
import com.wallet.wallet_service.wallet.pin.PinService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static com.wallet.wallet_service.ledger.LedgerEntryType.CREDIT;
import static com.wallet.wallet_service.ledger.LedgerEntryType.DEBIT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransferServiceTest {

    private static final Long SENDER_USER_ID = 10L;
    private static final Long RECIPIENT_USER_ID = 20L;
    private static final Long SENDER_WALLET_ID = 2L;       // bigger ID on purpose (see lock-order test)
    private static final Long RECIPIENT_WALLET_ID = 1L;
    private static final String KEY = "key-001";
    private static final String PIN = "4821";
    private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");

    @Mock private WalletRepository walletRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private LedgerEntryRepository ledgerEntryRepository;
    @Mock private RecipientService recipientService;
    @Mock private PinService pinService;
    @Mock private ReferenceIdGenerator referenceIdGenerator;
    @Mock private TransactionTemplate transactionTemplate;

    private TransferService transferService;
    private Wallet senderWallet;
    private Wallet recipientWallet;
    @Mock private WalletEventPublisher walletEvents;

    @BeforeEach
    void setUp() {
        TransferProperties limits = new TransferProperties(
                new BigDecimal("1.00"), new BigDecimal("10000.00"), new BigDecimal("25000.00"));

        transferService = new TransferService(walletRepository, transactionRepository, ledgerEntryRepository,
                recipientService, pinService, referenceIdGenerator, limits, transactionTemplate,
                Clock.fixed(NOW, ZoneOffset.UTC), walletEvents);

        senderWallet = TestEntities.withId(new Wallet(SENDER_USER_ID), SENDER_WALLET_ID);
        senderWallet.credit(new BigDecimal("1000.00"));
        recipientWallet = TestEntities.withId(new Wallet(RECIPIENT_USER_ID), RECIPIENT_WALLET_ID);
        User recipient = TestEntities.withId(new User("Priya", "priya@test.com", "hash"), RECIPIENT_USER_ID);

        when(walletRepository.findByUserId(SENDER_USER_ID)).thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByUserId(RECIPIENT_USER_ID)).thenReturn(Optional.of(recipientWallet));
        when(walletRepository.findByIdForUpdate(SENDER_WALLET_ID)).thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(RECIPIENT_WALLET_ID)).thenReturn(Optional.of(recipientWallet));
        when(walletRepository.findById(SENDER_WALLET_ID)).thenReturn(Optional.of(senderWallet));
        when(recipientService.resolveRecipient(eq(SENDER_USER_ID), anyString())).thenReturn(recipient);
        when(transactionRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.empty());
        when(transactionRepository.sumSuccessfulTransfersSince(anyLong(), any())).thenReturn(BigDecimal.ZERO);
        when(transactionRepository.saveAndFlush(any(Transaction.class)))
                .thenAnswer(invocation -> TestEntities.withId(invocation.<Transaction>getArgument(0), 100L));
        when(referenceIdGenerator.generate()).thenReturn("TXN20261203TEST0001");

        // Run the transaction callback directly, as if a real transaction wrapped it
        when(transactionTemplate.execute(any()))
                .thenAnswer(invocation -> invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
    }

    private TransferRequest request(String amount) {
        return new TransferRequest("priya@test.com", new BigDecimal(amount), "Dinner", PIN);
    }

    @Test
    void successfulTransfer_movesMoney_andWritesDebitAndCreditLedgerEntries() {
        TransferResponse response = transferService.transfer(SENDER_USER_ID, request("200.00"), KEY);

        assertThat(response.transaction().status()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(senderWallet.getBalance()).isEqualByComparingTo("800.00");
        assertThat(recipientWallet.getBalance()).isEqualByComparingTo("200.00");
        assertThat(response.balanceAfter()).isEqualByComparingTo("800.00");

        ArgumentCaptor<LedgerEntry> ledger = ArgumentCaptor.forClass(LedgerEntry.class);
        verify(ledgerEntryRepository, times(2)).save(ledger.capture());
        assertThat(ledger.getAllValues()).extracting(LedgerEntry::getEntryType).containsExactly(DEBIT, CREDIT);
        verify(walletEvents).transferCompleted(any(Transaction.class), eq(SENDER_USER_ID), any(User.class));
    }

    @Test
    void insufficientBalance_isRecordedAsFailed_andNoMoneyMoves() {
        TransferResponse response = transferService.transfer(SENDER_USER_ID, request("5000.00"), KEY);

        assertThat(response.transaction().status()).isEqualTo(TransactionStatus.FAILED);
        assertThat(response.transaction().failureReason()).isEqualTo("Insufficient wallet balance");
        assertThat(senderWallet.getBalance()).isEqualByComparingTo("1000.00");
        assertThat(recipientWallet.getBalance()).isEqualByComparingTo("0.00");
        verify(ledgerEntryRepository, never()).save(any());
        verifyNoInteractions(walletEvents);
    }

    @Test
    void dailyLimitExceeded_isRecordedAsFailed() {
        when(transactionRepository.sumSuccessfulTransfersSince(eq(SENDER_WALLET_ID), any()))
                .thenReturn(new BigDecimal("24900.00"));

        TransferResponse response = transferService.transfer(SENDER_USER_ID, request("200.00"), KEY);

        assertThat(response.transaction().status()).isEqualTo(TransactionStatus.FAILED);
        assertThat(response.transaction().failureReason()).contains("Daily transfer limit");
        assertThat(senderWallet.getBalance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void amountAboveMaximum_isRejected_beforePinOrMoneyMovement() {
        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request("10000.01"), KEY))
                .isInstanceOf(TransferLimitException.class);

        verifyNoInteractions(pinService, transactionTemplate);
    }

    @Test
    void wrongPin_stopsTheTransfer() {
        doThrow(new InvalidPinException(2)).when(pinService).verifyPin(SENDER_USER_ID, PIN);

        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request("200.00"), KEY))
                .isInstanceOf(InvalidPinException.class);

        verifyNoInteractions(transactionTemplate);
        assertThat(senderWallet.getBalance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void retryWithSameKey_returnsOriginalResult_withoutMovingMoneyAgain() {
        Transaction original = TestEntities.withId(Transaction.pendingTransfer("TXN-ORIGINAL",
                SENDER_WALLET_ID, RECIPIENT_WALLET_ID, new BigDecimal("200.00"), null, KEY), 99L);
        original.markSuccess(null, NOW);
        when(transactionRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.of(original));

        TransferResponse response = transferService.transfer(SENDER_USER_ID, request("200.00"), KEY);

        assertThat(response.transaction().referenceId()).isEqualTo("TXN-ORIGINAL");
        verifyNoInteractions(pinService, transactionTemplate);
        assertThat(senderWallet.getBalance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void sameKeyWithDifferentAmount_isRejectedAsConflict() {
        Transaction original = TestEntities.withId(Transaction.pendingTransfer("TXN-ORIGINAL",
                SENDER_WALLET_ID, RECIPIENT_WALLET_ID, new BigDecimal("200.00"), null, KEY), 99L);
        when(transactionRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.of(original));

        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request("300.00"), KEY))
                .isInstanceOf(IdempotencyKeyConflictException.class);
    }

    @Test
    void walletsAreLockedInIdOrder_toPreventDeadlocks() {
        transferService.transfer(SENDER_USER_ID, request("200.00"), KEY);

        InOrder inOrder = inOrder(walletRepository);
        inOrder.verify(walletRepository).findByIdForUpdate(RECIPIENT_WALLET_ID);   // ID 1 first
        inOrder.verify(walletRepository).findByIdForUpdate(SENDER_WALLET_ID);      // then ID 2
    }
}