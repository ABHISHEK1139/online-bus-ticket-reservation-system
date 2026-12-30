package com.klu.busreservation.bus.repository;

import com.klu.busreservation.bus.entity.Bus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BusRepository extends JpaRepository<Bus, Long> {

    boolean existsByBusNumber(String busNumber);

    boolean existsByBusNumberAndIdNot(String busNumber, Long id);

    List<Bus> findByOperatorId(Long operatorId);
}
