package com.klu.busreservation.payment.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RequestHeader;
import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.payment.dto.PaymentRequest;
import com.klu.busreservation.payment.dto.PaymentResponse;
import com.klu.busreservation.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PaymentController {

    private final PaymentService paymentService;

    private final String internalKey;

    public PaymentController(PaymentService paymentService, @Value("${app.internal-key}") String internalKey) {
        this.paymentService = paymentService;
        this.internalKey = internalKey;
    }

    @PostMapping("/internal/payments/{bookingId}/refund")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refund(@PathVariable Long bookingId,
            @RequestHeader("X-Internal-Key") String key) {
        if (!internalKey.equals(key)) {
            throw new AccessDeniedException("Invalid internal key");
        }
        paymentService.refund(bookingId);
    }

    @PostMapping("/api/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse pay(@AuthenticationPrincipal AuthenticatedUser user,
                               @Valid @RequestBody PaymentRequest request) {
        return paymentService.pay(user, request);
    }

    @GetMapping("/api/payments/my")
    public List<PaymentResponse> myPayments(@AuthenticationPrincipal AuthenticatedUser user) {
        return paymentService.myPayments(user);
    }

    @GetMapping("/api/payments/booking/{bookingId}")
    public List<PaymentResponse> paymentsForBooking(@AuthenticationPrincipal AuthenticatedUser user,
                                                    @PathVariable Long bookingId) {
        return paymentService.paymentsForBooking(user, bookingId);
    }
}
