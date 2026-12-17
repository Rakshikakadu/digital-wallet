package com.wallet.notification_service.config;

import com.wallet.notification_service.events.WalletTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    private static final int PARTITIONS = 3;   // must be >= the source topic's partitions
    private static final int REPLICAS = 1;

    @Bean
    public NewTopic transferCompletedDlt() {
        return TopicBuilder.name(WalletTopics.TRANSFER_COMPLETED_DLT).partitions(PARTITIONS).replicas(REPLICAS).build();
    }

    @Bean
    public NewTopic moneyAddedDlt() {
        return TopicBuilder.name(WalletTopics.MONEY_ADDED_DLT).partitions(PARTITIONS).replicas(REPLICAS).build();
    }
}