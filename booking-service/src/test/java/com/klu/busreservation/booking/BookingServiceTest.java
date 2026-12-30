package com.klu.busreservation.booking;

import com.klu.busreservation.booking.client.ScheduleClient;
import com.klu.busreservation.booking.client.ScheduleClient.ScheduleInfo;
import com.klu.busreservation.booking.dto.BookingResponse;
import com.klu.busreservation.booking.dto.CreateBookingRequest;
import com.klu.busreservation.booking.kafka.BookingEventPublisher;
import com.klu.busreservation.booking.model.Booking;
import com.klu.busreservation.booking.model.BookingStatus;
import com.klu.busreservation.booking.repository.BookingRepository;
import com.klu.busreservation.booking.service.BookingService;
import com.klu.busreservation.common.exception.BadRequestException;
import com.klu.busreservation.common.exception.ConflictException;
import com.klu.busreservation.common.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private ScheduleClient scheduleClient;
    @Mock
    private BookingEventPublisher eventPublisher;
    @Mock
    private org.springframework.transaction.PlatformTransactionManager transactionManager;

    @InjectMocks
    private BookingService bookingService;

    private final AuthenticatedUser user =
            new AuthenticatedUser(7L, "demo@klu.in", "Demo User", "PASSENGER");

    private ScheduleInfo schedule() {
        return new ScheduleInfo(1L, 1L, "Vijayawada", "Hyderabad", 1L, "AP39AB1234",
                "AC_SEATER", 40, "06:00", "12:30", new BigDecimal("650.00"), java.time.LocalDate.now().plusDays(2).toString());
    }

    private Booking existingBooking(long id, long userId, List<Integer> seats, BookingStatus status) {
        Booking b = new Booking();
        b.setId(id);
        b.setPnr("ABCD1234");
        b.setUserId(userId);
        b.setEmail("demo@klu.in");
        b.setScheduleId(1L);
        b.setSeatNumbers(seats);
        b.setPassengerName("Demo User");
        b.setPassengerAge(21);
        b.setPassengerGender("MALE");
        b.setTotalFare(new BigDecimal("650.00"));
        b.setStatus(status);
        return b;
    }

    @BeforeEach
    void stubSave() {
        // save() returns the entity with an id assigned, like JPA would.
        org.mockito.Mockito.lenient().when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(inv -> {
                    Booking b = inv.getArgument(0);
                    if (b.getId() == null) {
                        b.setId(99L);
                    }
                    return b;
                });
    }

    @Test
    void createBooking_success_calculatesFareAndPublishesEvent() {
        when(scheduleClient.fetchSchedule(1L, "Bearer token")).thenReturn(schedule());
        when(bookingRepository.findByScheduleIdAndStatusNot(1L, BookingStatus.CANCELLED))
                .thenReturn(List.of(existingBooking(1L, 8L, List.of(1, 2), BookingStatus.CONFIRMED)));
        when(bookingRepository.existsByPnr(anyString())).thenReturn(false);

        BookingResponse response = bookingService.createBooking(user,
                new CreateBookingRequest(1L, List.of(5, 6), "Demo User", 21, "MALE"),
                "Bearer token");

        assertThat(response.status()).isEqualTo(BookingStatus.PENDING_PAYMENT);
        assertThat(response.source()).isEqualTo("Vijayawada");
        assertThat(response.destination()).isEqualTo("Hyderabad");
        assertThat(response.busNumber()).isEqualTo("AP39AB1234");
        assertThat(response.seatNumbers()).containsExactly(5, 6);
        assertThat(response.totalFare()).isEqualByComparingTo("1300.00");
        assertThat(response.pnr()).matches("[A-Z0-9]{8}");
        verify(eventPublisher).publish(eq("BOOKING_CREATED"), any(Booking.class), anyString());
    }

    @Test
    void createBooking_seatAlreadyBooked_throwsConflict() {
        when(scheduleClient.fetchSchedule(1L, null)).thenReturn(schedule());
        when(bookingRepository.findByScheduleIdAndStatusNot(1L, BookingStatus.CANCELLED))
                .thenReturn(List.of(existingBooking(1L, 8L, List.of(5), BookingStatus.CONFIRMED)));

        assertThatThrownBy(() -> bookingService.createBooking(user,
                new CreateBookingRequest(1L, List.of(5, 6), "Demo User", 21, "MALE"), null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already booked");

        verify(bookingRepository, never()).save(any());
        verify(eventPublisher, never()).publish(anyString(), any(), anyString());
    }

    @Test
    void createBooking_seatOutOfRange_throwsBadRequest() {
        when(scheduleClient.fetchSchedule(1L, null)).thenReturn(schedule());

        assertThatThrownBy(() -> bookingService.createBooking(user,
                new CreateBookingRequest(1L, List.of(41), "Demo User", 21, "MALE"), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("out of range");
    }

    @Test
    void cancelBooking_success_setsCancelledAndPublishesEvent() {
        Booking booking = existingBooking(3L, 7L, List.of(5), BookingStatus.CONFIRMED);
        when(bookingRepository.findById(3L)).thenReturn(Optional.of(booking));

        BookingResponse response = bookingService.cancelBooking(user, 3L);

        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(response.refundStatus()).isEqualTo("PENDING");
        verify(eventPublisher).publish(eq("BOOKING_CANCELLED"), any(Booking.class), anyString());
    }

    @Test
    void cannotCancelOrConfirmAfterDeparture() {
        Booking booking = existingBooking(3L, 7L, List.of(5), BookingStatus.PENDING_PAYMENT);
        booking.setTravelDate("2000-01-01");
        booking.setDepartureTime("06:00");
        when(bookingRepository.findById(3L)).thenReturn(Optional.of(booking));
        assertThatThrownBy(() -> bookingService.cancelBooking(user, 3L)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> bookingService.confirmBooking(3L)).isInstanceOf(ConflictException.class);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void cancelBooking_alreadyCancelled_throwsConflict() {
        Booking booking = existingBooking(3L, 7L, List.of(5), BookingStatus.CANCELLED);
        when(bookingRepository.findById(3L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(user, 3L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already cancelled");
    }

    @Test
    void confirmBooking_setsConfirmedAndPublishesEvent() {
        Booking booking = existingBooking(4L, 7L, List.of(5), BookingStatus.PENDING_PAYMENT);
        when(bookingRepository.findById(4L)).thenReturn(Optional.of(booking));

        BookingResponse response = bookingService.confirmBooking(4L);

        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        verify(eventPublisher).publish(eq("BOOKING_CONFIRMED"), any(Booking.class), anyString());
        verify(bookingRepository).save(booking);
    }

    @Test
    void seatMap_returnsBookedSeatsAndFare() {
        when(scheduleClient.fetchSchedule(1L, null)).thenReturn(schedule());
        when(bookingRepository.findByScheduleIdAndStatusNot(1L, BookingStatus.CANCELLED))
                .thenReturn(List.of(
                        existingBooking(1L, 8L, List.of(2, 1), BookingStatus.CONFIRMED),
                        existingBooking(2L, 9L, List.of(9), BookingStatus.PENDING_PAYMENT)));

        var seatMap = bookingService.seatMap(1L, null);

        assertThat(seatMap.totalSeats()).isEqualTo(40);
        assertThat(seatMap.bookedSeats()).containsExactly(1, 2, 9);
        assertThat(seatMap.fare()).isEqualByComparingTo("650.00");
        verify(bookingRepository, never()).findById(anyLong());
    }
}
