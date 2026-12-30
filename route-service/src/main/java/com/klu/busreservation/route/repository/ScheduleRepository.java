package com.klu.busreservation.route.repository;

import com.klu.busreservation.route.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    List<Schedule> findByRouteIdInAndTravelDateOrderByDepartureTimeAsc(
            Collection<Long> routeIds, LocalDate travelDate);

    List<Schedule> findByRouteIdInAndTravelDateGreaterThanEqualOrderByTravelDateAscDepartureTimeAsc(
            Collection<Long> routeIds, LocalDate travelDate);

    List<Schedule> findByTravelDateOrderByDepartureTimeAsc(LocalDate travelDate);

    List<Schedule> findByTravelDateGreaterThanEqualOrderByTravelDateAscDepartureTimeAsc(
            LocalDate travelDate);
}
