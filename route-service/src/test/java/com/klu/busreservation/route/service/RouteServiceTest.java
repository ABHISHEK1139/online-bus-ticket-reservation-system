package com.klu.busreservation.route.service;

import com.klu.busreservation.common.exception.ResourceNotFoundException;
import com.klu.busreservation.route.dto.RouteRequest;
import com.klu.busreservation.route.dto.RouteResponse;
import com.klu.busreservation.route.entity.Route;
import com.klu.busreservation.route.repository.RouteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouteServiceTest {

    @Mock
    private RouteRepository repository;

    @InjectMocks
    private RouteService service;

    @Test
    void createSavesRoute() {
        when(repository.save(any(Route.class))).thenAnswer(inv -> {
            Route route = inv.getArgument(0);
            route.setId(1L);
            return route;
        });

        RouteResponse response = service.create(new RouteRequest("Vijayawada", "Hyderabad", 275));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.source()).isEqualTo("Vijayawada");
        assertThat(response.destination()).isEqualTo("Hyderabad");
        assertThat(response.distanceKm()).isEqualTo(275);
    }

    @Test
    void getByIdThrowsNotFoundForMissingRoute() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Route not found with id 42");
    }

    @Test
    void updateAppliesChanges() {
        Route existing = new Route("Vijayawada", "Hyderabad", 275);
        existing.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(any(Route.class))).thenAnswer(inv -> inv.getArgument(0));

        RouteResponse response = service.update(1L, new RouteRequest("Vijayawada", "Hyderabad", 280));

        assertThat(response.distanceKm()).isEqualTo(280);
    }
}
