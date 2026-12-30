package com.klu.busreservation.payment.controller;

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

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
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
