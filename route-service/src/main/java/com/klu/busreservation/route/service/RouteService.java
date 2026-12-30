package com.klu.busreservation.route.service;

import com.klu.busreservation.common.exception.ResourceNotFoundException;
import com.klu.busreservation.route.dto.RouteRequest;
import com.klu.busreservation.route.dto.RouteResponse;
import com.klu.busreservation.route.entity.Route;
import com.klu.busreservation.route.repository.RouteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RouteService {

    private final RouteRepository repository;

    public RouteService(RouteRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<RouteResponse> listAll() {
        return repository.findAll().stream().map(RouteResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public RouteResponse getById(Long id) {
        return RouteResponse.from(findOrThrow(id));
    }

    @Transactional
    public RouteResponse create(RouteRequest request) {
        return RouteResponse.from(repository.save(request.toEntity()));
    }

    @Transactional
    public RouteResponse update(Long id, RouteRequest request) {
        Route route = findOrThrow(id);
        route.setSource(request.source());
        route.setDestination(request.destination());
        route.setDistanceKm(request.distanceKm());
        return RouteResponse.from(repository.save(route));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    private Route findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found with id " + id));
    }
}
