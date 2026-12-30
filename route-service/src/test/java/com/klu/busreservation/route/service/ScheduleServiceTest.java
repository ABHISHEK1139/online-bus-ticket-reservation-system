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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduleServiceTest {

    @Mock
    private ScheduleRepository scheduleRepository;

    @Mock
    private RouteRepository routeRepository;

    @Mock
    private BusClient busClient;

    @InjectMocks
    private ScheduleService service;

    private Route vijayawadaHyderabad;
    private Route vijayawadaChennai;
    private LocalDate travelDate;

    @BeforeEach
    void setUp() {
        vijayawadaHyderabad = new Route("Vijayawada", "Hyderabad", 275);
        vijayawadaHyderabad.setId(1L);
        vijayawadaChennai = new Route("Vijayawada", "Chennai", 430);
        vijayawadaChennai.setId(2L);
        travelDate = LocalDate.now().plusDays(1);
    }

    private Schedule schedule(Long id, Long routeId, Long busId, LocalTime departure) {
        Schedule s = new Schedule(routeId, busId, travelDate, departure,
                departure.plusHours(6), BigDecimal.valueOf(605));
        s.setId(id);
        return s;
    }

    @Test
    void searchFiltersBySourceDestinationAndDateAndEnrichesBus() {
        when(routeRepository.findAll()).thenReturn(List.of(vijayawadaHyderabad, vijayawadaChennai));
        when(scheduleRepository.findByRouteIdInAndTravelDateOrderByDepartureTimeAsc(
                eq(Set.of(1L)), eq(travelDate)))
                .thenReturn(List.of(
                        schedule(10L, 1L, 1L, LocalTime.of(6, 0)),
                        schedule(11L, 1L, 2L, LocalTime.of(21, 30))));
        when(busClient.getBus(1L)).thenReturn(
                new BusSummary(1L, 1L, "AP39Z1001", "AC_SEATER", 40, "WiFi"));
        when(busClient.getBus(2L)).thenReturn(
                new BusSummary(2L, 1L, "AP39Z1002", "AC_SLEEPER", 36, "Blanket"));

        List<ScheduleResponse> results =
                service.search("vijayawada", "HYDERABAD", travelDate);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).source()).isEqualTo("Vijayawada");
        assertThat(results.get(0).destination()).isEqualTo("Hyderabad");
        assertThat(results.get(0).busNumber()).isEqualTo("AP39Z1001");
        assertThat(results.get(0).busType()).isEqualTo("AC_SEATER");
        assertThat(results.get(0).totalSeats()).isEqualTo(40);
        assertThat(results.get(1).busNumber()).isEqualTo("AP39Z1002");
        assertThat(results.get(1).totalSeats()).isEqualTo(36);
    }

    @Test
    void searchReturnsEmptyWhenNoRouteMatches() {
        when(routeRepository.findAll()).thenReturn(List.of(vijayawadaHyderabad, vijayawadaChennai));

        List<ScheduleResponse> results = service.search("Vijayawada", "Delhi", travelDate);

        assertThat(results).isEmpty();
        verify(scheduleRepository, never())
                .findByRouteIdInAndTravelDateOrderByDepartureTimeAsc(any(), any());
    }

    @Test
    void getByIdDegradesGracefullyWhenBusServiceIsDown() {
        when(scheduleRepository.findById(10L))
                .thenReturn(Optional.of(schedule(10L, 1L, 1L, LocalTime.of(6, 0))));
        when(routeRepository.findById(1L)).thenReturn(Optional.of(vijayawadaHyderabad));
        when(busClient.getBus(1L)).thenReturn(null);

        ScheduleResponse response = service.getById(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.source()).isEqualTo("Vijayawada");
        assertThat(response.busId()).isEqualTo(1L);
        assertThat(response.busNumber()).isNull();
        assertThat(response.busType()).isNull();
        assertThat(response.totalSeats()).isNull();
        assertThat(response.fare()).isEqualByComparingTo(BigDecimal.valueOf(605));
    }

    @Test
    void getByIdThrowsNotFoundForMissingSchedule() {
        when(scheduleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Schedule not found with id 99");
    }

    @Test
    void createRejectsUnknownRoute() {
        when(routeRepository.existsById(99L)).thenReturn(false);

        ScheduleRequest request = new ScheduleRequest(99L, 1L, travelDate,
                LocalTime.of(6, 0), LocalTime.of(11, 30), BigDecimal.valueOf(605));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Route not found");
        verify(scheduleRepository, never()).save(any());
    }
}
