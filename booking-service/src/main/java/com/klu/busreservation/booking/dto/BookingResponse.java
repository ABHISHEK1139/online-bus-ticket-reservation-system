package com.klu.busreservation.booking.dto;

import com.klu.busreservation.booking.model.Booking;
import com.klu.busreservation.booking.model.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
        Long id,
        String pnr,
        Long userId,
        String email,
        Long scheduleId,
        List<Integer> seatNumbers,
        String passengerName,
        Integer passengerAge,
        String passengerGender,
        BigDecimal totalFare,
        BookingStatus status,
        String source,
        String destination,
        String busNumber,
        String travelDate,
        String departureTime,
        String arrivalTime,
        String refundStatus,
        LocalDateTime createdAt) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(
                b.getId(), b.getPnr(), b.getUserId(), b.getEmail(), b.getScheduleId(),
                b.getSeatNumbers(), b.getPassengerName(), b.getPassengerAge(),
                b.getPassengerGender(), b.getTotalFare(), b.getStatus(),
                b.getSource(), b.getDestination(), b.getBusNumber(), b.getTravelDate(),
                b.getDepartureTime(), b.getArrivalTime(), b.getRefundStatus(), b.getCreatedAt());
    }
}
