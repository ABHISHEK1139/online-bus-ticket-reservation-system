package com.klu.busreservation.booking.service;

import com.klu.busreservation.booking.dto.BookingResponse;
import com.klu.busreservation.booking.model.Booking;
import com.klu.busreservation.booking.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class RefundService {
    private static final Logger log = LoggerFactory.getLogger(RefundService.class);
    private final BookingRepository bookings;
    private final RestClient payments;

    public RefundService(BookingRepository bookings,
                         @Value("${app.payment-service-url:http://localhost:8086}") String url,
                         @Value("${app.internal-key}") String key) {
        this.bookings = bookings;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        payments = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeader("X-Internal-Key", key).build();
    }

    // Cancellation commits before the remote call. A failed delivery remains retryable.
    public BookingResponse process(BookingResponse booking) {
        if (!"PENDING".equals(booking.refundStatus())) {
            return booking;
        }
        try {
            payments.post().uri("/internal/payments/{id}/refund", booking.id())
                    .retrieve().toBodilessEntity();
        } catch (RestClientException ex) {
            log.warn("Refund for booking {} will be retried: {}", booking.id(), ex.getMessage());
            return booking;
        }
        Booking updated = bookings.findById(booking.id()).orElseThrow();
        updated.setRefundStatus("REFUNDED");
        return BookingResponse.from(bookings.save(updated));
    }

    @Scheduled(fixedDelay = 30000)
    public void retryPending() {
        for (Booking booking : bookings.findByRefundStatus("PENDING")) {
            process(BookingResponse.from(booking));
        }
    }
}
