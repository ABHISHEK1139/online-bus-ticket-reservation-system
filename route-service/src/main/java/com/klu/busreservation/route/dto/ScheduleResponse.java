package com.klu.busreservation.route.dto;

import com.klu.busreservation.route.entity.Route;
import com.klu.busreservation.route.entity.Schedule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Schedule joined with its route source/destination and a bus summary fetched
 * from bus-service. busNumber/busType/totalSeats are null when bus-service is
 * unreachable.
 */
public record ScheduleResponse(
        Long id,
        Long routeId,
        String source,
        String destination,
        Long busId,
        String busNumber,
        String busType,
        Integer totalSeats,
        LocalTime departureTime,
        LocalTime arrivalTime,
        BigDecimal fare,
        LocalDate travelDate
) {
    public static ScheduleResponse of(Schedule schedule, Route route, BusSummary bus) {
        return new ScheduleResponse(
                schedule.getId(),
                schedule.getRouteId(),
                route == null ? null : route.getSource(),
                route == null ? null : route.getDestination(),
                schedule.getBusId(),
                bus == null ? null : bus.busNumber(),
                bus == null ? null : bus.busType(),
                bus == null ? null : bus.totalSeats(),
                schedule.getDepartureTime(),
                schedule.getArrivalTime(),
                schedule.getFare(),
                schedule.getTravelDate());
    }
}
