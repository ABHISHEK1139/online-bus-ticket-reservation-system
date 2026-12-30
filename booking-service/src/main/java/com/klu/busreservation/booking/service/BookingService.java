package com.klu.busreservation.booking.service;

import com.klu.busreservation.booking.client.ScheduleClient;
import com.klu.busreservation.booking.client.ScheduleClient.ScheduleInfo;
import com.klu.busreservation.booking.dto.BookingResponse;
import com.klu.busreservation.booking.dto.CreateBookingRequest;
import com.klu.busreservation.booking.dto.SeatMapResponse;
import com.klu.busreservation.booking.kafka.BookingEventPublisher;
import com.klu.busreservation.booking.model.Booking;
import com.klu.busreservation.booking.model.BookingStatus;
import com.klu.busreservation.booking.repository.BookingRepository;
import com.klu.busreservation.common.exception.BadRequestException;
import com.klu.busreservation.common.exception.ConflictException;
import com.klu.busreservation.common.exception.ResourceNotFoundException;
import com.klu.busreservation.common.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class BookingService {

    private static final String PNR_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookingRepository bookingRepository;
    private final ScheduleClient scheduleClient;
    private final BookingEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;

    /**
     * One lock per schedule, held across the seat-check + insert + commit so
     * two concurrent requests can never book the same seat. (Single-instance
     * guard; a multi-instance deployment would use a distributed lock or a
     * unique constraint on a seat-reservation table.)
     */
    private final ConcurrentHashMap<Long, ReentrantLock> scheduleLocks = new ConcurrentHashMap<>();

    public BookingService(BookingRepository bookingRepository,
                          ScheduleClient scheduleClient,
                          BookingEventPublisher eventPublisher,
                          PlatformTransactionManager transactionManager) {
        this.bookingRepository = bookingRepository;
        this.scheduleClient = scheduleClient;
        this.eventPublisher = eventPublisher;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    private ReentrantLock lockFor(Long scheduleId) {
        return scheduleLocks.computeIfAbsent(scheduleId, id -> new ReentrantLock());
    }

    /** Seat availability: total seats + fare from route-service, taken seats from local bookings. */
    public SeatMapResponse seatMap(Long scheduleId, String authorizationHeader) {
        ScheduleInfo schedule = scheduleClient.fetchSchedule(scheduleId, authorizationHeader);
        return new SeatMapResponse(scheduleId, schedule.totalSeats(),
                bookedSeats(scheduleId), schedule.fare());
    }

    public BookingResponse createBooking(AuthenticatedUser user, CreateBookingRequest request,
                                         String authorizationHeader) {
        ReentrantLock lock = lockFor(request.scheduleId());
        lock.lock();
        try {
            return transactionTemplate.execute(status -> doCreateBooking(user, request, authorizationHeader));
        } finally {
            lock.unlock();
        }
    }

    private void requireUpcoming(String date, String time) {
        if (date != null && time != null && !LocalDateTime.parse(date + "T" + time)
                .isAfter(LocalDateTime.now(ZoneId.of("Asia/Kolkata")))) {
            throw new ConflictException("This bus has already departed");
        }
    }

    private BookingResponse doCreateBooking(AuthenticatedUser user, CreateBookingRequest request,
                                            String authorizationHeader) {
        ScheduleInfo schedule = scheduleClient.fetchSchedule(request.scheduleId(), authorizationHeader);

        requireUpcoming(schedule.travelDate(), schedule.departureTime());
        if (schedule.totalSeats() == null) {
            throw new BadRequestException("Bus availability is temporarily unavailable");
        }
        List<Integer> seats = request.seatNumbers();
        if (new HashSet<>(seats).size() != seats.size()) {
            throw new BadRequestException("Duplicate seat numbers in request");
        }
        for (Integer seat : seats) {
            if (seat == null || seat < 1 || seat > schedule.totalSeats()) {
                throw new BadRequestException(
                        "Seat " + seat + " is out of range 1.." + schedule.totalSeats());
            }
        }
        Set<Integer> taken = new HashSet<>(bookedSeats(request.scheduleId()));
        List<Integer> conflicts = seats.stream().filter(taken::contains).toList();
        if (!conflicts.isEmpty()) {
            throw new ConflictException("Seat(s) already booked: " + conflicts);
        }

        Booking booking = new Booking();
        booking.setPnr(generateUniquePnr());
        booking.setUserId(user.userId());
        booking.setEmail(user.email());
        booking.setScheduleId(request.scheduleId());
        booking.setSource(schedule.source());
        booking.setDestination(schedule.destination());
        booking.setBusNumber(schedule.busNumber());
        booking.setTravelDate(schedule.travelDate());
        booking.setDepartureTime(schedule.departureTime());
        booking.setArrivalTime(schedule.arrivalTime());
        booking.setSeatNumbers(seats.stream().sorted().toList());
        booking.setPassengerName(request.passengerName());
        booking.setPassengerAge(request.passengerAge());
        booking.setPassengerGender(request.passengerGender());
        booking.setTotalFare(schedule.fare().multiply(BigDecimal.valueOf(seats.size())));
        booking.setStatus(BookingStatus.PENDING_PAYMENT);

        Booking saved = bookingRepository.save(booking);
        eventPublisher.publish("BOOKING_CREATED", saved,
                "Booking created with PNR " + saved.getPnr() + " for seat(s) "
                        + saved.getSeatNumbers() + ". Please complete payment to confirm.");
        return BookingResponse.from(saved);
    }

    public List<BookingResponse> myBookings(AuthenticatedUser user) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(user.userId()).stream()
                .map(BookingResponse::from)
                .toList();
    }

    public BookingResponse getBooking(AuthenticatedUser user, Long id) {
        Booking booking = findOrThrow(id);
        assertOwnerOrAdmin(user, booking);
        return BookingResponse.from(booking);
    }

    public BookingResponse cancelBooking(AuthenticatedUser user, Long id) {
        Long scheduleId = findOrThrow(id).getScheduleId();
        ReentrantLock lock = lockFor(scheduleId);
        lock.lock();
        try {
            return transactionTemplate.execute(status -> doCancelBooking(user, id));
        } finally {
            lock.unlock();
        }
    }

    private BookingResponse doCancelBooking(AuthenticatedUser user, Long id) {
        Booking booking = findOrThrow(id);
        assertOwnerOrAdmin(user, booking);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Booking " + booking.getPnr() + " is already cancelled");
        }
        requireUpcoming(booking.getTravelDate(), booking.getDepartureTime());
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            booking.setRefundStatus("PENDING");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);
        eventPublisher.publish("BOOKING_CANCELLED", saved,
                "Booking with PNR " + saved.getPnr() + " has been cancelled.");
        return BookingResponse.from(saved);
    }

    /**
     * Internal callback from payment-service after a successful payment.
     * Idempotent: confirming an already-confirmed booking is a no-op.
     */
    @Transactional
    public BookingResponse confirmBooking(Long id) {
        Booking booking = findOrThrow(id);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Cannot confirm cancelled booking " + booking.getPnr());
        }
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            return BookingResponse.from(booking);
        }
        requireUpcoming(booking.getTravelDate(), booking.getDepartureTime());
        booking.setStatus(BookingStatus.CONFIRMED);
        Booking saved = bookingRepository.save(booking);
        eventPublisher.publish("BOOKING_CONFIRMED", saved,
                "Booking confirmed! Your PNR is " + saved.getPnr()
                        + ", seat(s) " + saved.getSeatNumbers() + ". Happy journey!");
        return BookingResponse.from(saved);
    }

    /** Internal lookup used by payment-service to verify amount/status/owner. */
    public BookingResponse getBookingInternal(Long id) {
        return BookingResponse.from(findOrThrow(id));
    }

    private List<Integer> bookedSeats(Long scheduleId) {
        Set<Integer> taken = new TreeSet<>();
        for (Booking b : bookingRepository.findByScheduleIdAndStatusNot(scheduleId, BookingStatus.CANCELLED)) {
            taken.addAll(b.getSeatNumbers());
        }
        return List.copyOf(taken);
    }

    private Booking findOrThrow(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    private void assertOwnerOrAdmin(AuthenticatedUser user, Booking booking) {
        if (!user.isAdmin() && !booking.getUserId().equals(user.userId())) {
            throw new AccessDeniedException("Booking belongs to another passenger");
        }
    }

    private String generateUniquePnr() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                sb.append(PNR_CHARS.charAt(RANDOM.nextInt(PNR_CHARS.length())));
            }
            String pnr = sb.toString();
            if (!bookingRepository.existsByPnr(pnr)) {
                return pnr;
            }
        }
        throw new IllegalStateException("Could not generate a unique PNR");
    }
}
