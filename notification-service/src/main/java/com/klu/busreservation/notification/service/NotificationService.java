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
        try {
            BookingEvent event = objectMapper.readValue(payload, BookingEvent.class);
            if (event.userId() == null || event.type() == null) {
                log.warn("Dropping booking event without userId/type: {}", payload);
                return;
            }
            Notification notification = new Notification();
            notification.setUserId(event.userId());
            notification.setEmail(event.email());
            notification.setType(event.type());
            notification.setMessage(event.message() != null ? event.message() : event.type());
            notification.setBookingId(event.bookingId());
            notification.setPnr(event.pnr());
            notification.setRead(false);
            notificationRepository.save(notification);
            log.info("Stored {} notification for user {} (booking {})",
                    event.type(), event.userId(), event.bookingId());
        } catch (Exception e) {
            log.warn("Failed to process booking event (dropping): {} -- {}", payload, e.getMessage());
        }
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
