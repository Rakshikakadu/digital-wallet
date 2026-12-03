package com.wallet.wallet_service.transaction;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "transactions",
        indexes = {
                @Index(name = "idx_transactions_from_wallet", columnList = "from_wallet_id"),
                @Index(name = "idx_transactions_to_wallet", columnList = "to_wallet_id"),
                @Index(name = "idx_transactions_created_at", columnList = "created_at")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference_id", nullable = false, unique = true, length = 20)
    private String referenceId;

    @Column(name = "from_wallet_id")
    private Long fromWalletId;                       // null for ADD_MONEY

    @Column(name = "to_wallet_id", nullable = false)
    private Long toWalletId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status;

    @Column(length = 100)
    private String note;

    @Column(name = "idempotency_key", unique = true, length = 100)
    private String idempotencyKey;

    @Column(name = "external_reference", length = 100)
    private String externalReference;                // payment provider's ID

    @Column(name = "failure_reason")
    private String failureReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    private Transaction(String referenceId, Long fromWalletId, Long toWalletId, BigDecimal amount,
                        TransactionType type, String note, String idempotencyKey) {
        this.referenceId = referenceId;
        this.fromWalletId = fromWalletId;
        this.toWalletId = toWalletId;
        this.amount = amount;
        this.type = type;
        this.note = note;
        this.idempotencyKey = idempotencyKey;
        this.status = TransactionStatus.PENDING;
    }

    public static Transaction pendingAddMoney(String referenceId, Long walletId,
                                              BigDecimal amount, String idempotencyKey) {
        return new Transaction(referenceId, null, walletId, amount,
                TransactionType.ADD_MONEY, null, idempotencyKey);
    }

    public static Transaction pendingTransfer(String referenceId, Long fromWalletId, Long toWalletId,
                                              BigDecimal amount, String note, String idempotencyKey) {
        return new Transaction(referenceId, fromWalletId, toWalletId, amount,
                TransactionType.TRANSFER, note, idempotencyKey);
    }

    public void markSuccess(String externalReference, Instant completedAt) {
        requirePending();
        this.status = TransactionStatus.SUCCESS;
        this.externalReference = externalReference;
        this.completedAt = completedAt;
    }

    public void markFailed(String failureReason, Instant completedAt) {
        requirePending();
        this.status = TransactionStatus.FAILED;
        this.failureReason = failureReason;
        this.completedAt = completedAt;
    }

    public boolean isAddMoneyFor(Long walletId, BigDecimal amount) {
        return type == TransactionType.ADD_MONEY
                && toWalletId.equals(walletId)
                && this.amount.compareTo(amount) == 0;
    }

    public boolean isTransferFor(Long fromWalletId, Long toWalletId, BigDecimal amount) {
        return type == TransactionType.TRANSFER
                && this.fromWalletId.equals(fromWalletId)
                && this.toWalletId.equals(toWalletId)
                && this.amount.compareTo(amount) == 0;
    }

    private void requirePending() {
        if (status != TransactionStatus.PENDING) {
            throw new IllegalStateException("Transaction " + referenceId + " is already " + status);
        }
    }

    public boolean isVisibleTo(Long walletId) {
        if (walletId.equals(fromWalletId)) {
            return true;                                   // sender sees everything they sent
        }
        return walletId.equals(toWalletId)
                && (type == TransactionType.ADD_MONEY || status == TransactionStatus.SUCCESS);
    }

    public TransactionDirection directionFor(Long walletId) {
        if (type == TransactionType.ADD_MONEY) {
            return TransactionDirection.ADDED;
        }
        return walletId.equals(fromWalletId) ? TransactionDirection.SENT : TransactionDirection.RECEIVED;
    }
}