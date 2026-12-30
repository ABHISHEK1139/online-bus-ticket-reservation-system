package com.klu.busreservation.route.client;

import com.klu.busreservation.route.dto.BusSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Calls bus-service for bus details used in schedule responses.
 * Failures degrade gracefully: returns null so search still works with
 * busNumber/busType/totalSeats unset when bus-service is down.
 */
@Component
public class BusClient {

    private static final Logger log = LoggerFactory.getLogger(BusClient.class);

    private final RestClient restClient;

    public BusClient(@Value("${app.bus-service-url:http://localhost:8083}") String busServiceUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(busServiceUrl)
                .build();
    }

    public BusSummary getBus(Long busId) {
        try {
            return restClient.get()
                    .uri("/api/buses/{id}", busId)
                    .retrieve()
                    .body(BusSummary.class);
        } catch (Exception e) {
            log.warn("Could not fetch bus {} from bus-service: {}", busId, e.getMessage());
            return null;
        }
    }
}
