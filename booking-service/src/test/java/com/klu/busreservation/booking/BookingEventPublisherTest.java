package com.klu.busreservation.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.busreservation.booking.kafka.BookingEventPublisher;
import com.klu.busreservation.booking.model.Booking;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingEventPublisherTest {
    @Mock
    private KafkaTemplate<String, String> kafka;

    @Test
    void sendsOnlyAfterCommit() {
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));
        var publisher = new BookingEventPublisher(kafka, new ObjectMapper());
        var booking = new Booking();
        booking.setId(42L);
        TransactionSynchronizationManager.initSynchronization();
        try {
            publisher.publish("BOOKING_CREATED", booking, "Created");
            verifyNoInteractions(kafka);
            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(TransactionSynchronization::afterCommit);
            verify(kafka).send(eq("booking-events"), eq("42"), anyString());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
