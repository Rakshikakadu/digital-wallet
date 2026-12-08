package com.wallet.wallet_service.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    private static final int PARTITIONS = 3;
    private static final int REPLICAS = 1;    // 3 in production

    @Bean
    public NewTopic transferCompletedTopic() {
        return TopicBuilder.name(WalletTopics.TRANSFER_COMPLETED).partitions(PARTITIONS).replicas(REPLICAS).build();
    }

    @Bean
    public NewTopic moneyAddedTopic() {
        return TopicBuilder.name(WalletTopics.MONEY_ADDED).partitions(PARTITIONS).replicas(REPLICAS).build();
    }
}