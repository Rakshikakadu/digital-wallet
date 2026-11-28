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
                @Index(name = "idx_transactions_to_wallet", columnList = "to_wallet_id")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "from_wallet_id")
    private Long fromWalletId;              // null for ADD_MONEY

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

    @Column(name = "idempotency_key", unique = true, length = 100)
    private String idempotencyKey;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    private Transaction(Long fromWalletId, Long toWalletId, BigDecimal amount,
                        TransactionType type, String idempotencyKey) {
        this.fromWalletId = fromWalletId;
        this.toWalletId = toWalletId;
        this.amount = amount;
        this.type = type;
        this.status = TransactionStatus.SUCCESS;
        this.idempotencyKey = idempotencyKey;
    }

    public static Transaction addMoney(Long walletId, BigDecimal amount, String idempotencyKey) {
        return new Transaction(null, walletId, amount, TransactionType.ADD_MONEY, idempotencyKey);
    }

    public static Transaction transfer(Long fromWalletId, Long toWalletId,
                                       BigDecimal amount, String idempotencyKey) {
        return new Transaction(fromWalletId, toWalletId, amount, TransactionType.TRANSFER, idempotencyKey);
    }
}