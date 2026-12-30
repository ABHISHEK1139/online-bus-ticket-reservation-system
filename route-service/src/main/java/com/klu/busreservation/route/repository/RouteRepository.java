package com.klu.busreservation.route.repository;

import com.klu.busreservation.route.entity.Route;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RouteRepository extends JpaRepository<Route, Long> {
}
