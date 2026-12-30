package com.klu.busreservation.payment.dto;

import com.klu.busreservation.payment.model.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PaymentRequest(
        @NotNull(message = "bookingId is required")
        Long bookingId,

        @NotNull(message = "amount is required")
        @Positive(message = "amount must be greater than zero")
        BigDecimal amount,

        @NotNull(message = "method is required (UPI, CARD or NETBANKING)")
        PaymentMethod method) {
}
