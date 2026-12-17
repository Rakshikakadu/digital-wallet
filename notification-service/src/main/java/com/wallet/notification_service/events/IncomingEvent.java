package com.wallet.notification_service.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record IncomingEvent(
        UUID eventId,
        String eventType,
        int version,
        Instant occurredAt,
        JsonNode payload
) {}