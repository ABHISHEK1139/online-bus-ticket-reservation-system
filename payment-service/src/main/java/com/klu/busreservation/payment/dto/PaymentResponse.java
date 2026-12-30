package com.klu.busreservation.payment.dto;

import com.klu.busreservation.payment.model.Payment;
import com.klu.busreservation.payment.model.PaymentMethod;
import com.klu.busreservation.payment.model.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
        Long id,
        Long bookingId,
        Long userId,
        BigDecimal amount,
        PaymentMethod method,
        PaymentStatus status,
        String transactionRef,
        String invoiceNumber,
        LocalDateTime createdAt) {

    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(
                p.getId(), p.getBookingId(), p.getUserId(), p.getAmount(),
                p.getMethod(), p.getStatus(), p.getTransactionRef(),
                p.getInvoiceNumber(), p.getCreatedAt());
    }
}
