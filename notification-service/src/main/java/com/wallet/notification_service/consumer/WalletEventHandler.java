package com.wallet.notification_service.consumer;

import com.wallet.notification_service.events.IncomingEvent;
import com.wallet.notification_service.events.MoneyAddedPayload;
import com.wallet.notification_service.events.TransferCompletedPayload;
import com.wallet.notification_service.notification.Notification;
import com.wallet.notification_service.notification.NotificationRepository;
import com.wallet.notification_service.notification.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletEventHandler {

    private static final String TRANSFER_COMPLETED_EVENT = "TransferCompleted";
    private static final String MONEY_ADDED_EVENT = "MoneyAdded";

    private final NotificationRepository notificationRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    @Transactional
    public void handle(IncomingEvent event) {
        if (processedEventRepository.existsById(event.eventId())) {
            log.info("Skipping duplicate event {} ({})", event.eventId(), event.eventType());
            return;
        }

        switch (event.eventType()) {
            case TRANSFER_COMPLETED_EVENT -> onTransferCompleted(
                    jsonMapper.treeToValue(event.payload(), TransferCompletedPayload.class));
            case MONEY_ADDED_EVENT -> onMoneyAdded(
                    jsonMapper.treeToValue(event.payload(), MoneyAddedPayload.class));
            default -> log.warn("Ignoring unknown event type {}", event.eventType());
        }

        processedEventRepository.save(new ProcessedEvent(event.eventId(), event.eventType(), clock.instant()));
    }

    private void onTransferCompleted(TransferCompletedPayload p) {
        requireFields(p.referenceId(), p.senderUserId(), p.recipientUserId(), p.amount());
        String amount = rupees(p.amount());

        notificationRepository.save(Notification.create(p.recipientUserId(), NotificationType.MONEY_RECEIVED,
                "Money received", "You received " + amount + " from " + p.senderName(), p.referenceId()));

        notificationRepository.save(Notification.create(p.senderUserId(), NotificationType.MONEY_SENT,
                "Money sent", "You sent " + amount + " to " + p.recipientName(), p.referenceId()));
    }

    private void onMoneyAdded(MoneyAddedPayload p) {
        requireFields(p.referenceId(), p.userId(), p.amount());
        notificationRepository.save(Notification.create(p.userId(), NotificationType.MONEY_ADDED,
                "Money added", rupees(p.amount()) + " added to your wallet", p.referenceId()));
    }

    private static void requireFields(Object... values) {
        for (Object value : values) {
            if (value == null) {
                throw new InvalidEventException("Event payload is missing required fields");
            }
        }
    }

    private static String rupees(BigDecimal amount) {
        return "₹" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}