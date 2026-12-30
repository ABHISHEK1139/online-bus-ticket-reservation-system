package com.klu.busreservation.booking.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.busreservation.booking.model.Booking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Publishes booking lifecycle events to the {@code booking-events} topic,
 * consumed by notification-service.
 *
 * <p>Failure-tolerant by design: publishing is asynchronous and any error
 * (e.g. no Kafka broker running) is logged and swallowed so the booking
 * itself always succeeds.
 */
@Component
public class BookingEventPublisher {

    public static final String TOPIC = "booking-events";

    private static final Logger log = LoggerFactory.getLogger(BookingEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public BookingEventPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publish(String type, Booking booking, String message) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(type, booking, message);
                }
            });
        } else {
            send(type, booking, message);
        }
    }

    private void send(String type, Booking booking, String message) {
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("type", type);
            event.put("bookingId", booking.getId());
            event.put("pnr", booking.getPnr());
            event.put("userId", booking.getUserId());
            event.put("email", booking.getEmail());
            event.put("message", message);
            event.put("timestamp", Instant.now().toString());

            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(TOPIC, String.valueOf(booking.getId()), payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.warn("Failed to publish {} event for booking {} (continuing): {}",
                                    type, booking.getId(), ex.getMessage());
                        } else {
                            log.debug("Published {} event for booking {}", type, booking.getId());
                        }
                    });
        } catch (Exception e) {
            // Never let event publishing break the booking flow.
            log.warn("Failed to publish {} event for booking {} (continuing): {}",
                    type, booking.getId(), e.getMessage());
        }
    }
}
