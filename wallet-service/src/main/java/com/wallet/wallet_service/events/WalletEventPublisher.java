package com.wallet.wallet_service.events;

import com.wallet.wallet_service.outbox.OutboxWriter;
import com.wallet.wallet_service.transaction.Transaction;
import com.wallet.wallet_service.user.User;
import com.wallet.wallet_service.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WalletEventPublisher {

    private final OutboxWriter outboxWriter;
    private final UserRepository userRepository;

    public void transferCompleted(Transaction tx, Long senderUserId, User recipient) {
        String senderName = userRepository.findById(senderUserId).map(User::getName).orElse("Unknown");

        var payload = new TransferCompletedPayload(
                tx.getReferenceId(), senderUserId, senderName,
                recipient.getId(), recipient.getName(),
                tx.getAmount(), tx.getNote(), tx.getCompletedAt());

        outboxWriter.write(WalletTopics.TRANSFER_COMPLETED, "TransferCompleted",
                String.valueOf(senderUserId), payload);
    }

    public void moneyAdded(Transaction tx, Long userId) {
        var payload = new MoneyAddedPayload(tx.getReferenceId(), userId, tx.getAmount(), tx.getCompletedAt());

        outboxWriter.write(WalletTopics.MONEY_ADDED, "MoneyAdded", String.valueOf(userId), payload);
    }
}