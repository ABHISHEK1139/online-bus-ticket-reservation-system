package com.klu.busreservation.route.dto;

/**
 * Subset of bus-service's bus representation used to enrich schedule
 * responses. Unknown JSON fields from bus-service are ignored.
 */
public record BusSummary(
        Long id,
        Long operatorId,
        String busNumber,
        String busType,
        Integer totalSeats,
        String amenities
) {
}
