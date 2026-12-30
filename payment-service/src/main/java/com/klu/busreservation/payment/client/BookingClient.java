package com.klu.busreservation.payment.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Calls booking-service's internal confirm endpoint after a successful
 * payment, authenticated with the shared X-Internal-Key header.
 */
@Component
public class BookingClient {

    private final RestClient restClient;
    private final String internalKey;

    public BookingClient(@Value("${app.booking-service-url:http://localhost:8085}") String bookingServiceUrl,
                         @Value("${app.internal-key:dev-internal-key}") String internalKey) {
        this.restClient = RestClient.builder().baseUrl(bookingServiceUrl).build();
        this.internalKey = internalKey;
    }

    /** Snapshot of a booking from booking-service's internal endpoint. */
    public record BookingInfo(Long id, Long userId, java.math.BigDecimal totalFare, String status) {
    }

    public BookingInfo getBooking(Long bookingId) {
        return restClient.get()
                .uri("/internal/bookings/{id}", bookingId)
                .header("X-Internal-Key", internalKey)
                .retrieve()
                .body(BookingInfo.class);
    }

    public void confirmBooking(Long bookingId) {
        restClient.post()
                .uri("/internal/bookings/{id}/confirm", bookingId)
                .header("X-Internal-Key", internalKey)
                .retrieve()
                .toBodilessEntity();
    }
}
