package com.klu.busreservation.booking.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.klu.busreservation.common.exception.BadRequestException;
import com.klu.busreservation.common.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

/**
 * Calls route-service to fetch schedule details (totalSeats, fare, ...) needed
 * for seat-map and fare calculation. The caller's JWT is forwarded.
 */
@Component
public class ScheduleClient {

    /** Mirrors route-service GET /api/schedules/{id} response. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ScheduleInfo(
            Long id,
            Long routeId,
            String source,
            String destination,
            Long busId,
            String busNumber,
            String busType,
            Integer totalSeats,
            String departureTime,
            String arrivalTime,
            BigDecimal fare,
            String travelDate) {
    }

    private final RestClient restClient;

    public ScheduleClient(@Value("${app.route-service-url:http://localhost:8084}") String routeServiceUrl) {
        this.restClient = RestClient.builder().baseUrl(routeServiceUrl).build();
    }

    public ScheduleInfo fetchSchedule(Long scheduleId, String authorizationHeader) {
        try {
            RestClient.RequestHeadersSpec<?> request = restClient.get()
                    .uri("/api/schedules/{id}", scheduleId);
            if (authorizationHeader != null && !authorizationHeader.isBlank()) {
                request = request.header("Authorization", authorizationHeader);
            }
            ScheduleInfo schedule = request.retrieve().body(ScheduleInfo.class);
            if (schedule == null) {
                throw new ResourceNotFoundException("Schedule not found: " + scheduleId);
            }
            return schedule;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Schedule not found: " + scheduleId);
        } catch (RestClientException e) {
            throw new BadRequestException("Unable to fetch schedule " + scheduleId
                    + " from route-service: " + e.getMessage());
        }
    }
}
