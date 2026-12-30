package com.klu.busreservation.bus.dto;

import com.klu.busreservation.bus.entity.Bus;
import com.klu.busreservation.bus.entity.BusType;

public record BusResponse(
        Long id,
        Long operatorId,
        String busNumber,
        BusType busType,
        int totalSeats,
        String amenities
) {
    public static BusResponse from(Bus b) {
        return new BusResponse(b.getId(), b.getOperatorId(), b.getBusNumber(),
                b.getBusType(), b.getTotalSeats(), b.getAmenities());
    }
}
