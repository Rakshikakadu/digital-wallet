package com.wallet.wallet_service.transaction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long>,
        JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    Optional<Transaction> findByReferenceId(String referenceId);

    @Query("""
            SELECT SUM(t.amount) FROM Transaction t
            WHERE t.fromWalletId = :walletId
              AND t.type = :type
              AND t.status = :status
              AND t.createdAt >= :since
            """)
    BigDecimal sumAmountSince(@Param("walletId") Long walletId,
                              @Param("type") TransactionType type,
                              @Param("status") TransactionStatus status,
                              @Param("since") Instant since);

    default BigDecimal sumSuccessfulTransfersSince(Long walletId, Instant since) {
        BigDecimal total = sumAmountSince(walletId, TransactionType.TRANSFER, TransactionStatus.SUCCESS, since);
        return total == null ? BigDecimal.ZERO : total;
    }
}