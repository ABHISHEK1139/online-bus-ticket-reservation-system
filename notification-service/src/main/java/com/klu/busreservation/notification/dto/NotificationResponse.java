package com.klu.busreservation.notification.dto;

import com.klu.busreservation.notification.model.Notification;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        Long userId,
        String email,
        String type,
        String message,
        Long bookingId,
        String pnr,
        boolean isRead,
        LocalDateTime createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId(), n.getUserId(), n.getEmail(), n.getType(), n.getMessage(),
                n.getBookingId(), n.getPnr(), n.isRead(), n.getCreatedAt());
    }
}
