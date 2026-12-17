package com.wallet.notification_service.consumer;

import com.wallet.notification_service.events.IncomingEvent;
import com.wallet.notification_service.events.WalletTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class WalletEventListener {

    private final JsonMapper jsonMapper;
    private final WalletEventHandler handler;

    @KafkaListener(topics = {WalletTopics.TRANSFER_COMPLETED, WalletTopics.MONEY_ADDED})
    public void onMessage(ConsumerRecord<String, String> record) {
        IncomingEvent event = jsonMapper.readValue(record.value(), IncomingEvent.class);

        log.info("Received {} ({}) from {} partition {} offset {}",
                event.eventType(), event.eventId(), record.topic(), record.partition(), record.offset());

        handler.handle(event);
    }
}