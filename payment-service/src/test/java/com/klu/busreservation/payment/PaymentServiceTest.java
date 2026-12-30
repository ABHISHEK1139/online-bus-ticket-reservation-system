package com.klu.busreservation.payment;

import com.klu.busreservation.common.exception.BadRequestException;
import com.klu.busreservation.common.exception.ConflictException;
import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.payment.client.BookingClient;
import com.klu.busreservation.payment.dto.PaymentRequest;
import com.klu.busreservation.payment.dto.PaymentResponse;
import com.klu.busreservation.payment.model.Payment;
import com.klu.busreservation.payment.model.PaymentMethod;
import com.klu.busreservation.payment.model.PaymentStatus;
import com.klu.busreservation.payment.repository.PaymentRepository;
import com.klu.busreservation.payment.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private BookingClient bookingClient;

    @InjectMocks
    private PaymentService paymentService;

    private final AuthenticatedUser user =
            new AuthenticatedUser(7L, "demo@klu.in", "Demo User", "PASSENGER");

    @BeforeEach
    void stubSave() {
        org.mockito.Mockito.lenient().when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(inv -> {
                    Payment p = inv.getArgument(0);
                    if (p.getId() == null) {
                        p.setId(55L);
                    }
                    return p;
                });
    }

    private void stubBooking(String fare, String status, Long ownerId) {
        when(bookingClient.getBooking(99L)).thenReturn(
                new BookingClient.BookingInfo(99L, ownerId, new BigDecimal(fare), status));
    }

    @Test
    void pay_success_generatesRefsAndConfirmsBooking() {
        stubBooking("1300.00", "PENDING_PAYMENT", 7L);
        PaymentResponse response = paymentService.pay(user,
                new PaymentRequest(99L, new BigDecimal("1300.00"), PaymentMethod.UPI));

        assertThat(response.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(response.transactionRef()).startsWith("TXN-");
        assertThat(response.invoiceNumber()).matches("INV-\\d{8}-55");
        verify(bookingClient).confirmBooking(99L);
    }

    @Test
    void pay_confirmCallbackFails_abortsCharge() {
        stubBooking("650.00", "PENDING_PAYMENT", 7L);
        doThrow(new RuntimeException("booking-service unreachable"))
                .when(bookingClient).confirmBooking(99L);
        assertThatThrownBy(() -> paymentService.pay(user,
                new PaymentRequest(99L, new BigDecimal("650.00"), PaymentMethod.CARD)))
                .hasMessage("booking-service unreachable");
    }

    @Test
    void refund_isIdempotent() {
        stubBooking("650.00", "CANCELLED", 7L);
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.SUCCESS);
        when(paymentRepository.findByBookingIdOrderByCreatedAtDesc(99L)).thenReturn(List.of(payment));
        paymentService.refund(99L);
        paymentService.refund(99L);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        verify(paymentRepository).save(payment);
    }

    @Test
    void refund_requiresCancellation() {
        stubBooking("650.00", "CONFIRMED", 7L);
        assertThatThrownBy(() -> paymentService.refund(99L)).isInstanceOf(ConflictException.class);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void pay_nonPositiveAmount_throwsBadRequest() {
        assertThatThrownBy(() -> paymentService.pay(user,
                new PaymentRequest(99L, BigDecimal.ZERO, PaymentMethod.UPI)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("greater than zero");

        verify(paymentRepository, never()).save(any());
        verify(bookingClient, never()).confirmBooking(any());
    }

    @Test
    void pay_amountMismatch_throwsBadRequest() {
        stubBooking("1300.00", "PENDING_PAYMENT", 7L);
        assertThatThrownBy(() -> paymentService.pay(user,
                new PaymentRequest(99L, new BigDecimal("1.00"), PaymentMethod.UPI)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not match");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void pay_cancelledBooking_throwsConflict() {
        stubBooking("1300.00", "CANCELLED", 7L);
        assertThatThrownBy(() -> paymentService.pay(user,
                new PaymentRequest(99L, new BigDecimal("1300.00"), PaymentMethod.UPI)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void pay_alreadyPaid_throwsConflict() {
        stubBooking("1300.00", "CONFIRMED", 7L);
        when(paymentRepository.existsByBookingIdAndStatus(99L, PaymentStatus.SUCCESS)).thenReturn(true);
        assertThatThrownBy(() -> paymentService.pay(user,
                new PaymentRequest(99L, new BigDecimal("1300.00"), PaymentMethod.UPI)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already paid");
    }

    @Test
    void pay_otherPassengersBooking_throwsAccessDenied() {
        stubBooking("1300.00", "PENDING_PAYMENT", 8L);
        assertThatThrownBy(() -> paymentService.pay(user,
                new PaymentRequest(99L, new BigDecimal("1300.00"), PaymentMethod.UPI)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void paymentsForBooking_otherPassenger_throwsAccessDenied() {
        Payment other = new Payment();
        other.setId(1L);
        other.setBookingId(99L);
        other.setUserId(8L);
        other.setAmount(new BigDecimal("650.00"));
        other.setMethod(PaymentMethod.UPI);
        other.setStatus(PaymentStatus.SUCCESS);
        other.setTransactionRef("TXN-x");
        other.setInvoiceNumber("INV-20261230-1");
        when(paymentRepository.findByBookingIdOrderByCreatedAtDesc(99L)).thenReturn(List.of(other));

        assertThatThrownBy(() -> paymentService.paymentsForBooking(user, 99L))
                .isInstanceOf(AccessDeniedException.class);
    }
}
