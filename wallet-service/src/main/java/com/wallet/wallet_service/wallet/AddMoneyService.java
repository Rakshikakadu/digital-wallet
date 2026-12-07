package com.wallet.wallet_service.wallet;

import com.wallet.wallet_service.common.exception.IdempotencyKeyConflictException;
import com.wallet.wallet_service.common.exception.InvalidRequestException;
import com.wallet.wallet_service.common.exception.ResourceNotFoundException;
import com.wallet.wallet_service.common.util.IdempotencyKeys;
import com.wallet.wallet_service.ledger.LedgerEntry;
import com.wallet.wallet_service.ledger.LedgerEntryRepository;
import com.wallet.wallet_service.payment.PaymentProvider;
import com.wallet.wallet_service.payment.PaymentRequest;
import com.wallet.wallet_service.payment.PaymentResult;
import com.wallet.wallet_service.transaction.ReferenceIdGenerator;
import com.wallet.wallet_service.transaction.Transaction;
import com.wallet.wallet_service.transaction.TransactionRepository;
import com.wallet.wallet_service.wallet.dto.AddMoneyResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import com.wallet.wallet_service.events.WalletEventPublisher;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class AddMoneyService {

    //private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 100;

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final PaymentProvider paymentProvider;
    private final ReferenceIdGenerator referenceIdGenerator;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final WalletEventPublisher walletEvents;

    public AddMoneyResponse addMoney(Long userId, BigDecimal amount, String idempotencyKey) {
        //validateIdempotencyKey(idempotencyKey);
        IdempotencyKeys.validate(idempotencyKey);

        Wallet wallet = findWallet(userId);

        // 1. Retry of a request we've already seen? Return the original result.
        var existing = transactionRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), wallet, amount);
        }

        // 2. Record the attempt as PENDING
        Transaction pending;
        try {
            pending = transactionTemplate.execute(status -> transactionRepository.saveAndFlush(
                    Transaction.pendingAddMoney(referenceIdGenerator.generate(), wallet.getId(), amount, idempotencyKey)));
        } catch (DataIntegrityViolationException e) {
            // Two identical requests arrived at the same moment; the other one won.
            // If no row exists, it was a different DB error, so rethrow the original.
            Transaction existingpre = transactionRepository.findByIdempotencyKey(idempotencyKey)
                    .orElseThrow(() -> e);
            return replay(existingpre, wallet, amount); }

        // 3. Charge the user, with NO database transaction open
        PaymentResult result = chargeSafely(pending, userId);

        // 4. Apply the result atomically
        return transactionTemplate.execute(status -> applyResult(pending.getId(), userId, result));
    }

    private PaymentResult chargeSafely(Transaction pending, Long userId) {
        try {
            return paymentProvider.charge(new PaymentRequest(pending.getReferenceId(), userId, pending.getAmount()));
        } catch (RuntimeException e) {
            log.error("Payment provider error for {}", pending.getReferenceId(), e);
            return PaymentResult.failed("Payment provider is unavailable. Please try again.");
        }
    }

    private AddMoneyResponse applyResult(Long transactionId, Long userId, PaymentResult result) {
        Transaction tx = transactionRepository.findById(transactionId).orElseThrow();
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId).orElseThrow();
        Instant now = clock.instant();

        if (result.success()) {
            wallet.credit(tx.getAmount());
            ledgerEntryRepository.save(
                    LedgerEntry.credit(tx.getId(), wallet.getId(), tx.getAmount(), wallet.getBalance()));
            tx.markSuccess(result.providerReference(), now);
            walletEvents.moneyAdded(tx, userId);                                 // ← new
        } else {
            tx.markFailed(result.failureReason(), now);
        }
        return AddMoneyResponse.of(tx, wallet.getBalance());
    }

    private AddMoneyResponse replay(Transaction tx, Wallet wallet, BigDecimal amount) {
        if (!tx.isAddMoneyFor(wallet.getId(), amount)) {
            throw new IdempotencyKeyConflictException();
        }
        BigDecimal currentBalance = findWallet(wallet.getUserId()).getBalance();
        return AddMoneyResponse.of(tx, currentBalance);
    }

//    private void validateIdempotencyKey(String key) {
//        if (key == null || key.isBlank() || key.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
//            throw new InvalidRequestException("Idempotency-Key must be 1 to 100 characters");
//        }
//    }

    private Wallet findWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", userId));
    }
}