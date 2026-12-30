package com.klu.busreservation.passenger.repository;

import com.klu.busreservation.passenger.entity.PassengerProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassengerProfileRepository extends JpaRepository<PassengerProfile, Long> {
}
