package com.wallet.wallet_service.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxProperties properties;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms}")
    public void publishPendingEvents() {
        transactionTemplate.executeWithoutResult(status -> {
            List<OutboxEvent> batch = outboxEventRepository.lockNextPendingBatch(properties.batchSize());

            int published = 0;
            for (OutboxEvent event : batch) {
                if (!publish(event)) {
                    break;                      // keep the order: stop at the first failure
                }
                published++;
            }
            if (published > 0) {
                log.info("Published {} outbox event(s) to Kafka", published);
            }
        });
    }

    private boolean publish(OutboxEvent event) {
        try {
            kafkaTemplate.send(event.getTopic(), event.getMessageKey(), event.getPayload())
                    .get(properties.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
            event.markPublished(clock.instant());
            return true;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            event.recordFailedAttempt("Interrupted while publishing", properties.maxAttempts());
            return false;

        } catch (Exception e) {
            String reason = rootCauseMessage(e);
            event.recordFailedAttempt(reason, properties.maxAttempts());
            log.warn("Outbox event {} ({}) failed, attempt {}/{}: {}",
                    event.getEventId(), event.getEventType(),
                    event.getAttempts(), properties.maxAttempts(), reason);
            return false;
        }
    }

    private static String rootCauseMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getClass().getSimpleName() + ": " + root.getMessage();
    }
}