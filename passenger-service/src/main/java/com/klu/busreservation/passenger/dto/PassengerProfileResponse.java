package com.klu.busreservation.passenger.dto;

import com.klu.busreservation.passenger.entity.PassengerProfile;

public record PassengerProfileResponse(
        Long userId,
        String name,
        String email,
        String phone,
        Integer age,
        String gender,
        String address
) {
    public static PassengerProfileResponse from(PassengerProfile p) {
        return new PassengerProfileResponse(
                p.getUserId(), p.getName(), p.getEmail(), p.getPhone(),
                p.getAge(), p.getGender(), p.getAddress());
    }
}
