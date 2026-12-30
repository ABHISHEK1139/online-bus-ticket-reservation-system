package com.klu.busreservation.booking.dto;

import java.math.BigDecimal;
import java.util.List;

/** Seat availability for one schedule, used by the seat-selection UI. */
public record SeatMapResponse(
        Long scheduleId,
        Integer totalSeats,
        List<Integer> bookedSeats,
        BigDecimal fare) {
}
