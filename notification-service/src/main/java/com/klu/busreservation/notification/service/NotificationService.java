package com.klu.busreservation.notification.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.busreservation.common.exception.ResourceNotFoundException;
import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.notification.dto.CreateNotificationRequest;
import com.klu.busreservation.notification.dto.NotificationResponse;
import com.klu.busreservation.notification.model.Notification;
import com.klu.busreservation.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    /** JSON shape published by booking-service on the booking-events topic. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BookingEvent(
            String type,
            Long bookingId,
            String pnr,
            Long userId,
            String email,
            String message,
            String timestamp) {
    }

    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;

    public NotificationService(NotificationRepository notificationRepository, ObjectMapper objectMapper) {
        this.notificationRepository = notificationRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Handles one booking-events Kafka message: parses the JSON event and
     * stores it as a notification row. Bad payloads are logged and dropped
     * so one poison message cannot stall the consumer.
     */
    @Transactional
    public void handleBookingEvent(String payload) {
        BookingEvent event;
        try {
            event = objectMapper.readValue(payload, BookingEvent.class);
        } catch (com.fasterxml.jackson.core.JsonProcessingException | IllegalArgumentException ex) {
            log.warn("Dropping malformed booking event");
            return;
        }
        if (event == null || event.userId() == null || event.type() == null) {
            log.warn("Dropping booking event without userId/type");
            return;
        }

        // Each lifecycle transition occurs once per PNR. Kafka can redeliver
        // after a database commit but before the consumer offset is committed.
        Notification notification = new Notification();
        if (event.bookingId() != null && event.pnr() != null) {
            String key = event.bookingId() + ":" + event.pnr() + ":" + event.type();
            if (notificationRepository.existsByEventKey(key)) {
                return;
            }
            notification.setEventKey(key);
        }
        notification.setUserId(event.userId());
        notification.setEmail(event.email());
        notification.setType(event.type());
        notification.setMessage(event.message() != null ? event.message() : event.type());
        notification.setBookingId(event.bookingId());
        notification.setPnr(event.pnr());
        notification.setRead(false);
        // Propagate storage errors to the Kafka listener's retry handler.
        notificationRepository.save(notification);
        log.info("Stored {} notification for user {} (booking {})",
                event.type(), event.userId(), event.bookingId());
    }

    public List<NotificationResponse> myNotifications(AuthenticatedUser user) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.userId()).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional
    public NotificationResponse markRead(AuthenticatedUser user, Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        if (!user.isAdmin() && !notification.getUserId().equals(user.userId())) {
            throw new AccessDeniedException("Notification belongs to another passenger");
        }
        notification.setRead(true);
        return NotificationResponse.from(notificationRepository.save(notification));
    }

    /** Manual creation through the internal endpoint (guarded by internal key). */
    @Transactional
    public NotificationResponse createInternal(CreateNotificationRequest request) {
        Notification notification = new Notification();
        notification.setUserId(request.userId());
        notification.setEmail(request.email());
        notification.setType(request.type());
        notification.setMessage(request.message());
        notification.setBookingId(request.bookingId());
        notification.setPnr(request.pnr());
        notification.setRead(false);
        return NotificationResponse.from(notificationRepository.save(notification));
    }
}
