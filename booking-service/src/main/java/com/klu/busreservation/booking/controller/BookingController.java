package com.klu.busreservation.booking.controller;

import com.klu.busreservation.booking.dto.BookingResponse;
import com.klu.busreservation.booking.dto.CreateBookingRequest;
import com.klu.busreservation.booking.dto.SeatMapResponse;
import com.klu.busreservation.booking.service.BookingService;
import com.klu.busreservation.booking.service.RefundService;
import com.klu.busreservation.common.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class BookingController {

    private final BookingService bookingService;
    private final String internalKey;
    private final RefundService refunds;

    public BookingController(BookingService bookingService, RefundService refunds,
                             @Value("${app.internal-key:dev-internal-key}") String internalKey) {
        this.refunds = refunds;
        this.bookingService = bookingService;
        this.internalKey = internalKey;
    }

    @GetMapping("/api/bookings/seats/{scheduleId}")
    public SeatMapResponse seatMap(@PathVariable Long scheduleId,
                                   @RequestHeader(value = "Authorization", required = false) String authorization) {
        return bookingService.seatMap(scheduleId, authorization);
    }

    @PostMapping("/api/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse createBooking(@AuthenticationPrincipal AuthenticatedUser user,
                                         @Valid @RequestBody CreateBookingRequest request,
                                         @RequestHeader(value = "Authorization", required = false) String authorization) {
        return bookingService.createBooking(user, request, authorization);
    }

    @GetMapping("/api/bookings/my")
    public List<BookingResponse> myBookings(@AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.myBookings(user);
    }

    @GetMapping("/api/bookings/{id}")
    public BookingResponse getBooking(@AuthenticationPrincipal AuthenticatedUser user,
                                      @PathVariable Long id) {
        return bookingService.getBooking(user, id);
    }

    @PostMapping("/api/bookings/{id}/cancel")
    public BookingResponse cancelBooking(@AuthenticationPrincipal AuthenticatedUser user,
                                         @PathVariable Long id) {
        return refunds.process(bookingService.cancelBooking(user, id));
    }

    /**
     * Service-to-service callback from payment-service. Not routed by the
     * gateway; guarded by the shared X-Internal-Key header.
     */
    @GetMapping("/internal/bookings/{id}")
    public BookingResponse getBookingInternal(@PathVariable Long id,
                                              @RequestHeader(value = "X-Internal-Key", required = false) String key) {
        if (key == null || !key.equals(internalKey)) {
            throw new AccessDeniedException("Invalid internal key");
        }
        return bookingService.getBookingInternal(id);
    }

    @PostMapping("/internal/bookings/{id}/confirm")
    public BookingResponse confirmBooking(@PathVariable Long id,
                                          @RequestHeader(value = "X-Internal-Key", required = false) String key) {
        if (key == null || !key.equals(internalKey)) {
            throw new AccessDeniedException("Invalid internal key");
        }
        return bookingService.confirmBooking(id);
    }
}
