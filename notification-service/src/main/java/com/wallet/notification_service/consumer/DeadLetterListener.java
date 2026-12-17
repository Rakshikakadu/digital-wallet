package com.wallet.notification_service.consumer;

import com.wallet.notification_service.events.WalletTopics;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
public class DeadLetterListener {

    @KafkaListener(
            topics = {WalletTopics.TRANSFER_COMPLETED_DLT, WalletTopics.MONEY_ADDED_DLT},
            groupId = "notification-service-dlt")
    public void onDeadLetter(ConsumerRecord<String, String> record) {
        log.error("DEAD LETTER from {} | reason: {} | partition {} offset {} | payload: {}",
                header(record, KafkaHeaders.DLT_ORIGINAL_TOPIC),
                header(record, KafkaHeaders.DLT_EXCEPTION_MESSAGE),
                record.partition(), record.offset(),
                record.value());
    }

    private static String header(ConsumerRecord<?, ?> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null ? "n/a" : new String(header.value(), StandardCharsets.UTF_8);
    }
}