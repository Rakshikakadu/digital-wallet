package com.wallet.wallet_service.transaction;

import com.wallet.wallet_service.common.dto.PageResponse;
import com.wallet.wallet_service.common.exception.ResourceNotFoundException;
import com.wallet.wallet_service.transaction.dto.TransactionHistoryItem;
import com.wallet.wallet_service.transaction.dto.TransactionReceipt;
import com.wallet.wallet_service.user.User;
import com.wallet.wallet_service.user.UserRepository;
import com.wallet.wallet_service.user.dto.PartyResponse;
import com.wallet.wallet_service.wallet.Wallet;
import com.wallet.wallet_service.wallet.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class TransactionHistoryService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<TransactionHistoryItem> getHistory(Long userId, TransactionFilter filter, int page, int size) {
        Long myWalletId = findWalletId(userId);

        Page<Transaction> result = transactionRepository.findAll(
                TransactionSpecifications.forHistory(myWalletId, filter),
                PageRequest.of(page, size, NEWEST_FIRST));

        Map<Long, PartyResponse> parties = loadParties(result.getContent());
        List<TransactionHistoryItem> items = result.getContent().stream()
                .map(tx -> TransactionHistoryItem.of(tx, myWalletId, parties))
                .toList();

        return PageResponse.of(result, items);
    }

    @Transactional(readOnly = true)
    public TransactionReceipt getReceipt(Long userId, String referenceId) {
        Long myWalletId = findWalletId(userId);

        Transaction tx = transactionRepository.findByReferenceId(referenceId)
                .filter(t -> t.isVisibleTo(myWalletId))
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", referenceId));

        return TransactionReceipt.of(tx, loadParties(List.of(tx)));
    }

    /** Loads names for all wallets in the list with 2 queries total, not 1 per row. */
    private Map<Long, PartyResponse> loadParties(List<Transaction> transactions) {
        Set<Long> walletIds = transactions.stream()
                .flatMap(tx -> Stream.of(tx.getFromWalletId(), tx.getToWalletId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (walletIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, Long> userIdByWalletId = walletRepository.findAllById(walletIds).stream()
                .collect(Collectors.toMap(Wallet::getId, Wallet::getUserId));

        Map<Long, User> usersById = userRepository.findAllById(userIdByWalletId.values()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return userIdByWalletId.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entry -> PartyResponse.from(usersById.get(entry.getValue()))));
    }

    private Long findWalletId(Long userId) {
        return walletRepository.findByUserId(userId)
                .map(Wallet::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", userId));
    }
}