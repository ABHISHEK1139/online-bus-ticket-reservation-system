package com.klu.busreservation.route.dto;

import com.klu.busreservation.route.entity.Route;

public record RouteResponse(Long id, String source, String destination, int distanceKm) {

    public static RouteResponse from(Route r) {
        return new RouteResponse(r.getId(), r.getSource(), r.getDestination(), r.getDistanceKm());
    }
}
