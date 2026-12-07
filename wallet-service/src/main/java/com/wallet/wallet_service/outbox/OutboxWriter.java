package com.wallet.wallet_service.outbox;

import com.wallet.wallet_service.events.EventEnvelope;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OutboxWriter {

    private static final int EVENT_VERSION = 1;

    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    /** Must run inside the caller's business transaction, so the event commits or rolls back with it. */
    @Transactional(propagation = Propagation.MANDATORY)
    public <T> void write(String topic, String eventType, String messageKey, T payload) {
        UUID eventId = UUID.randomUUID();
        EventEnvelope<T> envelope = new EventEnvelope<>(eventId, eventType, EVENT_VERSION, clock.instant(), payload);

        String json = jsonMapper.writeValueAsString(envelope);
        outboxEventRepository.save(OutboxEvent.pending(eventId, eventType, topic, messageKey, json));
    }
}