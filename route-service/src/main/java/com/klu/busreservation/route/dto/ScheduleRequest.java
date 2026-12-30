package com.klu.busreservation.route.dto;

import com.klu.busreservation.route.entity.Schedule;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record ScheduleRequest(
        @NotNull(message = "routeId is required")
        Long routeId,

        @NotNull(message = "busId is required")
        Long busId,

        @NotNull(message = "travelDate is required")
        LocalDate travelDate,

        @NotNull(message = "departureTime is required")
        LocalTime departureTime,

        @NotNull(message = "arrivalTime is required")
        LocalTime arrivalTime,

        @NotNull(message = "fare is required")
        @DecimalMin(value = "1.00", message = "fare must be at least 1")
        BigDecimal fare
) {
    public Schedule toEntity() {
        return new Schedule(routeId, busId, travelDate, departureTime, arrivalTime, fare);
    }
}
