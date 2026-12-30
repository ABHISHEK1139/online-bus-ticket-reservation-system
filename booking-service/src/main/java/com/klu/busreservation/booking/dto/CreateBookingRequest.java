package com.klu.busreservation.booking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.List;

public record CreateBookingRequest(
        @NotNull(message = "scheduleId is required")
        Long scheduleId,

        @NotEmpty(message = "select at least one seat")
        List<@Min(value = 1, message = "seat numbers start at 1") Integer> seatNumbers,

        @NotBlank(message = "passengerName is required")
        String passengerName,

        @NotNull(message = "passengerAge is required")
        @Min(value = 1, message = "passengerAge must be at least 1")
        @Max(value = 120, message = "passengerAge must be at most 120")
        Integer passengerAge,

        @NotBlank(message = "passengerGender is required")
        @Pattern(regexp = "MALE|FEMALE|OTHER", message = "passengerGender must be MALE, FEMALE or OTHER")
        String passengerGender) {
}
