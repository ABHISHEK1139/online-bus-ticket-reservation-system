package com.klu.busreservation.booking.repository;

import com.klu.busreservation.booking.model.Booking;
import com.klu.busreservation.booking.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    /** Active (non-cancelled) bookings for a schedule: their seats are taken. */
    List<Booking> findByScheduleIdAndStatusNot(Long scheduleId, BookingStatus status);

    List<Booking> findByRefundStatus(String refundStatus);

    Optional<Booking> findByPnr(String pnr);

    boolean existsByPnr(String pnr);
}
