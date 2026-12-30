package com.klu.busreservation.route.dto;

import com.klu.busreservation.route.entity.Route;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RouteRequest(
        @NotBlank(message = "source is required")
        @Size(max = 100, message = "source must be at most 100 characters")
        String source,

        @NotBlank(message = "destination is required")
        @Size(max = 100, message = "destination must be at most 100 characters")
        String destination,

        @Min(value = 1, message = "distanceKm must be at least 1")
        @Max(value = 5000, message = "distanceKm must be at most 5000")
        int distanceKm
) {
    public Route toEntity() {
        return new Route(source, destination, distanceKm);
    }
}
