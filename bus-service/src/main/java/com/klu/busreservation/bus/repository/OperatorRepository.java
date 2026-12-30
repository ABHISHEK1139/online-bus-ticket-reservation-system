package com.klu.busreservation.bus.repository;

import com.klu.busreservation.bus.entity.Operator;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OperatorRepository extends JpaRepository<Operator, Long> {
}
