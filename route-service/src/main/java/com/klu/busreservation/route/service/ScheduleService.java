package com.klu.busreservation.route.service;

import com.klu.busreservation.common.exception.BadRequestException;
import com.klu.busreservation.common.exception.ResourceNotFoundException;
import com.klu.busreservation.route.client.BusClient;
import com.klu.busreservation.route.dto.BusSummary;
import com.klu.busreservation.route.dto.ScheduleRequest;
import com.klu.busreservation.route.dto.ScheduleResponse;
import com.klu.busreservation.route.entity.Route;
import com.klu.busreservation.route.entity.Schedule;
import com.klu.busreservation.route.repository.RouteRepository;
import com.klu.busreservation.route.repository.ScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final RouteRepository routeRepository;
    private final BusClient busClient;

    public ScheduleService(ScheduleRepository scheduleRepository,
                           RouteRepository routeRepository,
                           BusClient busClient) {
        this.scheduleRepository = scheduleRepository;
        this.routeRepository = routeRepository;
        this.busClient = busClient;
    }

    /**
     * Search schedules by optional source, destination and travel date.
     * Without a date, returns today-and-future schedules. Each result is
     * joined with its route and enriched with a bus summary from bus-service
     * (null fields if bus-service is unreachable).
     */
    @Transactional(readOnly = true)
    public List<ScheduleResponse> search(String source, String destination, LocalDate date) {
        boolean filterByRoute = hasText(source) || hasText(destination);
        List<Route> routes = routeRepository.findAll().stream()
                .filter(r -> !hasText(source) || r.getSource().equalsIgnoreCase(source.trim()))
                .filter(r -> !hasText(destination) || r.getDestination().equalsIgnoreCase(destination.trim()))
                .toList();
        if (filterByRoute && routes.isEmpty()) {
            return List.of();
        }
        Map<Long, Route> routeById = routes.stream()
                .collect(Collectors.toMap(Route::getId, r -> r));
        Set<Long> routeIds = routeById.keySet();

        List<Schedule> schedules;
        if (filterByRoute && date != null) {
            schedules = scheduleRepository
                    .findByRouteIdInAndTravelDateOrderByDepartureTimeAsc(routeIds, date);
        } else if (filterByRoute) {
            schedules = scheduleRepository
                    .findByRouteIdInAndTravelDateGreaterThanEqualOrderByTravelDateAscDepartureTimeAsc(
                            routeIds, LocalDate.now());
        } else if (date != null) {
            schedules = scheduleRepository.findByTravelDateOrderByDepartureTimeAsc(date);
        } else {
            schedules = scheduleRepository
                    .findByTravelDateGreaterThanEqualOrderByTravelDateAscDepartureTimeAsc(LocalDate.now());
        }

        // Routes for schedules outside the filter set (unfiltered search).
        Map<Long, Route> allRoutes = new HashMap<>(routeById);
        schedules.stream()
                .map(Schedule::getRouteId)
                .filter(id -> !allRoutes.containsKey(id))
                .distinct()
                .forEach(id -> routeRepository.findById(id).ifPresent(r -> allRoutes.put(id, r)));

        Map<Long, BusSummary> busCache = new HashMap<>();
        var now = java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata"));
        return schedules.stream()
                .filter(s -> s.getTravelDate().atTime(s.getDepartureTime()).isAfter(now))
                .map(s -> ScheduleResponse.of(s, allRoutes.get(s.getRouteId()),
                        busCache.computeIfAbsent(s.getBusId(), busClient::getBus)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ScheduleResponse getById(Long id) {
        return enrich(findOrThrow(id));
    }

    @Transactional
    public ScheduleResponse create(ScheduleRequest request) {
        requireRoute(request.routeId());
        return enrich(scheduleRepository.save(request.toEntity()));
    }

    @Transactional
    public ScheduleResponse update(Long id, ScheduleRequest request) {
        Schedule schedule = findOrThrow(id);
        requireRoute(request.routeId());
        schedule.setRouteId(request.routeId());
        schedule.setBusId(request.busId());
        schedule.setTravelDate(request.travelDate());
        schedule.setDepartureTime(request.departureTime());
        schedule.setArrivalTime(request.arrivalTime());
        schedule.setFare(request.fare());
        return enrich(scheduleRepository.save(schedule));
    }

    @Transactional
    public void delete(Long id) {
        scheduleRepository.delete(findOrThrow(id));
    }

    private ScheduleResponse enrich(Schedule schedule) {
        Route route = routeRepository.findById(schedule.getRouteId()).orElse(null);
        return ScheduleResponse.of(schedule, route, busClient.getBus(schedule.getBusId()));
    }

    private Schedule findOrThrow(Long id) {
        return scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with id " + id));
    }

    private void requireRoute(Long routeId) {
        if (!routeRepository.existsById(routeId)) {
            throw new BadRequestException("Route not found with id " + routeId);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
