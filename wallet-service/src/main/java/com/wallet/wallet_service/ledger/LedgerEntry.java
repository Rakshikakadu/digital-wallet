package com.wallet.wallet_service.ledger;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "ledger_entries",
        indexes = @Index(name = "idx_ledger_wallet_created", columnList = "wallet_id, created_at")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", nullable = false)
    private Long transactionId;

    @Column(name = "wallet_id", nullable = false)
    private Long walletId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 10)
    private LedgerEntryType entryType;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 15, scale = 2)
    private BigDecimal balanceAfter;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    private LedgerEntry(Long transactionId, Long walletId, LedgerEntryType entryType,
                        BigDecimal amount, BigDecimal balanceAfter) {
        this.transactionId = transactionId;
        this.walletId = walletId;
        this.entryType = entryType;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
    }

    public static LedgerEntry credit(Long transactionId, Long walletId, BigDecimal amount, BigDecimal balanceAfter) {
        return new LedgerEntry(transactionId, walletId, LedgerEntryType.CREDIT, amount, balanceAfter);
    }

    public static LedgerEntry debit(Long transactionId, Long walletId, BigDecimal amount, BigDecimal balanceAfter) {
        return new LedgerEntry(transactionId, walletId, LedgerEntryType.DEBIT, amount, balanceAfter);
    }
}