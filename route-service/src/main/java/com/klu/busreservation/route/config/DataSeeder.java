package com.klu.busreservation.route.config;

import com.klu.busreservation.route.entity.Route;
import com.klu.busreservation.route.entity.Schedule;
import com.klu.busreservation.route.repository.RouteRepository;
import com.klu.busreservation.route.repository.ScheduleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Seeds 4 routes (ids 1-4 on a fresh database, saved in order) and schedules
 * for the next 7 days: 2 departures per route per day (06:00 and 21:30),
 * busId rotating 1-4 to match bus-service seed buses, fares 499-1299 based
 * on distance. Only seeds when the respective table is empty.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final RouteRepository routeRepository;
    private final ScheduleRepository scheduleRepository;

    public DataSeeder(RouteRepository routeRepository, ScheduleRepository scheduleRepository) {
        this.routeRepository = routeRepository;
        this.scheduleRepository = scheduleRepository;
    }

    @Override
    public void run(String... args) {
        if (routeRepository.count() == 0) {
            routeRepository.saveAll(List.of(
                    new Route("Vijayawada", "Hyderabad", 275),
                    new Route("Vijayawada", "Chennai", 430),
                    new Route("Hyderabad", "Bangalore", 570),
                    new Route("Vijayawada", "Visakhapatnam", 350)));
            log.info("Seeded 4 routes");
        }
        if (scheduleRepository.count() == 0) {
            List<Route> routes = routeRepository.findAll();
            List<Schedule> schedules = new ArrayList<>();
            LocalDate today = LocalDate.now();
            LocalTime[] departures = {LocalTime.of(6, 0), LocalTime.of(21, 30)};
            int counter = 0;
            for (int dayOffset = 0; dayOffset < 7; dayOffset++) {
                LocalDate travelDate = today.plusDays(dayOffset);
                for (Route route : routes) {
                    for (int i = 0; i < departures.length; i++) {
                        LocalTime departure = departures[i];
                        // Assume ~50 km/h average speed for arrival estimate.
                        long durationMinutes = Math.round(route.getDistanceKm() / 50.0 * 60);
                        LocalTime arrival = departure.plusMinutes(durationMinutes);
                        long fare = Math.min(1299, Math.max(499,
                                Math.round(route.getDistanceKm() * 2.2) + (i == 1 ? 100 : 0)));
                        long busId = (counter++ % 4) + 1;
                        schedules.add(new Schedule(route.getId(), busId, travelDate,
                                departure, arrival, BigDecimal.valueOf(fare)));
                    }
                }
            }
            scheduleRepository.saveAll(schedules);
            log.info("Seeded {} schedules for the next 7 days", schedules.size());
        }
    }
}
