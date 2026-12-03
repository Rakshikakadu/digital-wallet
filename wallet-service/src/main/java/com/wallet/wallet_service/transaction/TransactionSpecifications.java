package com.wallet.wallet_service.transaction;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

final class TransactionSpecifications {

    private TransactionSpecifications() {}

    static Specification<Transaction> forHistory(Long walletId, TransactionFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(visibleTo(walletId, root, cb));

            if (filter.direction() != null) {
                predicates.add(direction(walletId, filter.direction(), root, cb));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.fromInclusive() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), filter.fromInclusive()));
            }
            if (filter.toExclusive() != null) {
                predicates.add(cb.lessThan(root.<Instant>get("createdAt"), filter.toExclusive()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate visibleTo(Long walletId, Root<Transaction> root, CriteriaBuilder cb) {
        Predicate iSent = cb.equal(root.get("fromWalletId"), walletId);
        Predicate iReceived = cb.equal(root.get("toWalletId"), walletId);
        Predicate topUpOrSuccess = cb.or(
                cb.equal(root.get("type"), TransactionType.ADD_MONEY),
                cb.equal(root.get("status"), TransactionStatus.SUCCESS));
        return cb.or(iSent, cb.and(iReceived, topUpOrSuccess));
    }

    private static Predicate direction(Long walletId, TransactionDirection direction,
                                       Root<Transaction> root, CriteriaBuilder cb) {
        return switch (direction) {
            case SENT -> cb.and(
                    cb.equal(root.get("fromWalletId"), walletId),
                    cb.equal(root.get("type"), TransactionType.TRANSFER));
            case RECEIVED -> cb.and(
                    cb.equal(root.get("toWalletId"), walletId),
                    cb.equal(root.get("type"), TransactionType.TRANSFER));
            case ADDED -> cb.and(
                    cb.equal(root.get("toWalletId"), walletId),
                    cb.equal(root.get("type"), TransactionType.ADD_MONEY));
        };
    }
}