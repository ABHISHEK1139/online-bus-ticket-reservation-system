package com.klu.busreservation.payment.service;

import com.klu.busreservation.common.exception.BadRequestException;
import com.klu.busreservation.common.exception.ConflictException;
import com.klu.busreservation.common.exception.ResourceNotFoundException;
import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.payment.client.BookingClient;
import com.klu.busreservation.payment.dto.PaymentRequest;
import com.klu.busreservation.payment.dto.PaymentResponse;
import com.klu.busreservation.payment.model.Payment;
import com.klu.busreservation.payment.model.PaymentStatus;
import com.klu.busreservation.payment.repository.PaymentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private static final DateTimeFormatter INVOICE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final PaymentRepository paymentRepository;
    private final BookingClient bookingClient;

    public PaymentService(PaymentRepository paymentRepository, BookingClient bookingClient) {
        this.paymentRepository = paymentRepository;
        this.bookingClient = bookingClient;
    }

    /** Confirm the booking before committing the mock charge. */
    @Transactional
    public PaymentResponse pay(AuthenticatedUser user, PaymentRequest request) {
        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("amount must be greater than zero");
        }

        // Verify against booking-service: booking must exist, belong to the
        // caller, not be cancelled, and the amount must match the fare.
        BookingClient.BookingInfo booking;
        try {
            booking = bookingClient.getBooking(request.bookingId());
        } catch (org.springframework.web.client.HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Booking not found: " + request.bookingId());
        }
        if (booking == null) {
            throw new ResourceNotFoundException("Booking not found: " + request.bookingId());
        }
        if (!user.isAdmin() && !booking.userId().equals(user.userId())) {
            throw new AccessDeniedException("Booking belongs to another passenger");
        }
        if ("CANCELLED".equals(booking.status())) {
            throw new ConflictException("Cannot pay for a cancelled booking");
        }
        if (booking.totalFare() == null || request.amount().compareTo(booking.totalFare()) != 0) {
            throw new BadRequestException(
                    "amount " + request.amount() + " does not match booking fare " + booking.totalFare());
        }
        if (paymentRepository.existsByBookingIdAndStatus(request.bookingId(), PaymentStatus.SUCCESS)) {
            throw new ConflictException("Booking " + request.bookingId() + " is already paid");
        }

        Payment payment = new Payment();
        payment.setBookingId(request.bookingId());
        payment.setUserId(user.userId());
        payment.setAmount(request.amount());
        payment.setMethod(request.method());
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setTransactionRef("TXN-" + UUID.randomUUID());
        // Temporary unique value; replaced with INV-yyyyMMdd-<id> once the id exists.
        payment.setInvoiceNumber("INV-TMP-" + UUID.randomUUID());

        Payment saved = paymentRepository.save(payment);
        saved.setInvoiceNumber("INV-" + LocalDate.now().format(INVOICE_DATE) + "-" + saved.getId());
        saved = paymentRepository.save(saved);

        try {
            bookingClient.confirmBooking(request.bookingId());
        } catch (org.springframework.web.client.HttpClientErrorException.Conflict e) {
            throw new ConflictException("Booking can no longer be confirmed");
        }
        return PaymentResponse.from(saved);
    }

    /** Repeated deliveries of the same cancellation must not issue a second refund. */
    @Transactional
    public void refund(Long bookingId) {
        var booking = bookingClient.getBooking(bookingId);
        if (booking == null || !"CANCELLED".equals(booking.status())) {
            throw new ConflictException("Only cancelled bookings can be refunded");
        }
        var payment = paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId).stream()
                .filter(p -> p.getStatus() != PaymentStatus.FAILED)
                .findFirst().orElseThrow(() -> new ConflictException("Payment not yet available"));
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
        }
    }

    public List<PaymentResponse> myPayments(AuthenticatedUser user) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(user.userId()).stream()
                .map(PaymentResponse::from)
                .toList();
    }

    /** Payments for one booking: owner-or-ADMIN. */
    public List<PaymentResponse> paymentsForBooking(AuthenticatedUser user, Long bookingId) {
        List<Payment> payments = paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
        if (user.isAdmin()) {
            return payments.stream().map(PaymentResponse::from).toList();
        }
        List<Payment> own = payments.stream()
                .filter(p -> p.getUserId().equals(user.userId()))
                .toList();
        if (own.isEmpty() && !payments.isEmpty()) {
            throw new AccessDeniedException("Payments belong to another passenger");
        }
        return own.stream().map(PaymentResponse::from).toList();
    }
}
