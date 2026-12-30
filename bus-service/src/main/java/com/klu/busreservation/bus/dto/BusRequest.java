package com.klu.busreservation.bus.dto;

import com.klu.busreservation.bus.entity.Bus;
import com.klu.busreservation.bus.entity.BusType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BusRequest(
        @NotNull(message = "operatorId is required")
        Long operatorId,

        @NotBlank(message = "busNumber is required")
        @Size(max = 20, message = "busNumber must be at most 20 characters")
        String busNumber,

        @NotNull(message = "busType is required")
        BusType busType,

        @Min(value = 1, message = "totalSeats must be at least 1")
        @Max(value = 100, message = "totalSeats must be at most 100")
        int totalSeats,

        @Size(max = 255, message = "amenities must be at most 255 characters")
        String amenities
) {
    public Bus toEntity() {
        return new Bus(operatorId, busNumber, busType, totalSeats, amenities);
    }
}
