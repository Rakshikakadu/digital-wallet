package com.wallet.notification_service.config;

import com.wallet.notification_service.consumer.InvalidEventException;
import com.wallet.notification_service.events.WalletTopics;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import tools.jackson.core.JacksonException;

@Slf4j
@Configuration
public class KafkaErrorHandlingConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate,
                                                 KafkaRetryProperties retry) {
        // Where messages go after retries are used up: <topic>.DLT, same partition
        // Explicit DLT name: <original topic>.DLT, same partition (don't rely on library defaults)
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + WalletTopics.DLT_SUFFIX, record.partition()));

        // 1s → 2s → 4s (capped at max-interval), then give up
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(retry.maxRetries());
        backOff.setInitialInterval(retry.initialInterval().toMillis());
        backOff.setMultiplier(retry.multiplier());
        backOff.setMaxInterval(retry.maxInterval().toMillis());

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);

        // Permanent failures: skip retries, go straight to the DLT
        errorHandler.addNotRetryableExceptions(JacksonException.class, InvalidEventException.class);

        // Log every failed attempt
        errorHandler.setRetryListeners((record, ex, attempt) ->
                log.warn("Processing failed for {}-{}@{} (attempt {}): {}",
                        record.topic(), record.partition(), record.offset(), attempt, ex.getMessage()));

        return errorHandler;
    }
}