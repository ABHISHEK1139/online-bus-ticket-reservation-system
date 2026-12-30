package com.klu.busreservation.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Manual notification creation via the internal endpoint (testing/admin). */
public record CreateNotificationRequest(
        @NotNull(message = "userId is required")
        Long userId,

        String email,

        @NotBlank(message = "type is required")
        String type,

        @NotBlank(message = "message is required")
        String message,

        Long bookingId,

        String pnr) {
}
