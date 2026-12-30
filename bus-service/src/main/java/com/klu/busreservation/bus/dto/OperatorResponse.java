package com.klu.busreservation.bus.dto;

import com.klu.busreservation.bus.entity.Operator;

public record OperatorResponse(Long id, String name, String contactEmail, String phone) {

    public static OperatorResponse from(Operator o) {
        return new OperatorResponse(o.getId(), o.getName(), o.getContactEmail(), o.getPhone());
    }
}
