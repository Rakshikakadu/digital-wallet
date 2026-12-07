package com.wallet.wallet_service.transfer;

import com.wallet.wallet_service.common.exception.IdempotencyKeyConflictException;
import com.wallet.wallet_service.common.exception.ResourceNotFoundException;
import com.wallet.wallet_service.common.exception.TransferLimitException;
import com.wallet.wallet_service.common.util.IdempotencyKeys;
import com.wallet.wallet_service.events.WalletEventPublisher;
import com.wallet.wallet_service.ledger.LedgerEntry;
import com.wallet.wallet_service.ledger.LedgerEntryRepository;
import com.wallet.wallet_service.transaction.ReferenceIdGenerator;
import com.wallet.wallet_service.transaction.Transaction;
import com.wallet.wallet_service.transaction.TransactionRepository;
import com.wallet.wallet_service.transfer.dto.RecipientResponse;
import com.wallet.wallet_service.transfer.dto.TransferRequest;
import com.wallet.wallet_service.transfer.dto.TransferResponse;
import com.wallet.wallet_service.user.User;
import com.wallet.wallet_service.wallet.Wallet;
import com.wallet.wallet_service.wallet.WalletRepository;
import com.wallet.wallet_service.wallet.pin.PinService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TransferService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final RecipientService recipientService;
    private final PinService pinService;
    private final ReferenceIdGenerator referenceIdGenerator;
    private final TransferProperties limits;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final WalletEventPublisher walletEvents;

    public TransferResponse transfer(Long senderUserId, TransferRequest request, String idempotencyKey) {
        // 1. Basic checks
        IdempotencyKeys.validate(idempotencyKey);
        checkAmountLimits(request.amount());

        Wallet senderWallet = findWallet(senderUserId);
        User recipient = recipientService.resolveRecipient(senderUserId, request.recipientEmail());
        Wallet recipientWallet = findWallet(recipient.getId());

        // 2. Retry of a request we've already processed?
        Optional<Transaction> existing = transactionRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), senderWallet, recipientWallet, recipient, request.amount());
        }

        // 3. PIN check, in its own transaction so failed attempts are saved
        pinService.verifyPin(senderUserId, request.pin());

        // 4. Move the money atomically
        try {
            return transactionTemplate.execute(status ->
                    executeTransfer(senderWallet.getId(), recipientWallet.getId(), recipient, request, idempotencyKey));
        } catch (DataIntegrityViolationException e) {
            Transaction winner = transactionRepository.findByIdempotencyKey(idempotencyKey).orElseThrow(() -> e);
            return replay(winner, senderWallet, recipientWallet, recipient, request.amount());
        }
    }

    private TransferResponse executeTransfer(Long senderWalletId, Long recipientWalletId, User recipient,
                                             TransferRequest request, String idempotencyKey) {
        LockedWallets wallets = lockInOrder(senderWalletId, recipientWalletId);
        Wallet sender = wallets.sender();
        Wallet receiver = wallets.receiver();
        BigDecimal amount = request.amount();

        Transaction tx = transactionRepository.saveAndFlush(Transaction.pendingTransfer(
                referenceIdGenerator.generate(), sender.getId(), receiver.getId(),
                amount, request.note(), idempotencyKey));

        Instant now = clock.instant();

        Optional<String> failureReason = findFailureReason(sender, amount, now);

        if (failureReason.isPresent()) {
            tx.markFailed(failureReason.get(), now);
        } else  {
            sender.debit(amount);
            receiver.credit(amount);
            ledgerEntryRepository.save(LedgerEntry.debit(tx.getId(), sender.getId(), amount, sender.getBalance()));
            ledgerEntryRepository.save(LedgerEntry.credit(tx.getId(), receiver.getId(), amount, receiver.getBalance()));
            tx.markSuccess(null, now);
            walletEvents.transferCompleted(tx, sender.getUserId(), recipient);   // ← new
        }

        return TransferResponse.of(tx, RecipientResponse.from(recipient), sender.getBalance());
    }

    private Optional<String> findFailureReason(Wallet sender, BigDecimal amount, Instant now) {
        if (sender.getBalance().compareTo(amount) < 0) {
            return Optional.of("Insufficient wallet balance");
        }
        BigDecimal sentToday = transactionRepository.sumSuccessfulTransfersSince(sender.getId(), startOfToday(now));
        if (sentToday.add(amount).compareTo(limits.dailyLimit()) > 0) {
            return Optional.of("Daily transfer limit of ₹" + limits.dailyLimit().toPlainString() + " exceeded");
        }
        return Optional.empty();
    }

    private LockedWallets lockInOrder(Long senderWalletId, Long recipientWalletId) {
        Long firstId = Math.min(senderWalletId, recipientWalletId);
        Long secondId = Math.max(senderWalletId, recipientWalletId);

        Wallet first = walletRepository.findByIdForUpdate(firstId).orElseThrow();
        Wallet second = walletRepository.findByIdForUpdate(secondId).orElseThrow();

        return first.getId().equals(senderWalletId)
                ? new LockedWallets(first, second)
                : new LockedWallets(second, first);
    }

    private TransferResponse replay(Transaction tx, Wallet sender, Wallet receiver,
                                    User recipient, BigDecimal amount) {
        if (!tx.isTransferFor(sender.getId(), receiver.getId(), amount)) {
            throw new IdempotencyKeyConflictException();
        }
        BigDecimal currentBalance = walletRepository.findById(sender.getId()).orElseThrow().getBalance();
        return TransferResponse.of(tx, RecipientResponse.from(recipient), currentBalance);
    }

    private void checkAmountLimits(BigDecimal amount) {
        if (amount.compareTo(limits.minAmount()) < 0 || amount.compareTo(limits.maxAmount()) > 0) {
            throw new TransferLimitException(limits.minAmount(), limits.maxAmount());
        }
    }

    private Instant startOfToday(Instant now) {
        return LocalDate.ofInstant(now, BUSINESS_ZONE).atStartOfDay(BUSINESS_ZONE).toInstant();
    }

    private Wallet findWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", userId));
    }

    private record LockedWallets(Wallet sender, Wallet receiver) {}
}