package com.klu.busreservation.notification.kafka;

import com.klu.busreservation.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes booking lifecycle events published by booking-service.
 * If no Kafka broker is reachable the listener retries in the background;
 * the application still starts and serves its REST endpoints.
 */
@Component
public class BookingEventListener {

    private final NotificationService notificationService;

    public BookingEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "booking-events", groupId = "notification-service")
    public void onBookingEvent(String payload) {
        notificationService.handleBookingEvent(payload);
    }
}
