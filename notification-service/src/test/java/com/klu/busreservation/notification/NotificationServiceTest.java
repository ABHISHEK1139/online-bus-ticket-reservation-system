package com.klu.busreservation.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.notification.dto.NotificationResponse;
import com.klu.busreservation.notification.model.Notification;
import com.klu.busreservation.notification.repository.NotificationRepository;
import com.klu.busreservation.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationService notificationService;

    private final AuthenticatedUser user =
            new AuthenticatedUser(7L, "demo@klu.in", "Demo User", "PASSENGER");

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository, new ObjectMapper());
    }

    @Test
    void handleBookingEvent_savesNotificationRow() {
        String payload = """
                {"type":"BOOKING_CONFIRMED","bookingId":99,"pnr":"ABCD1234",
                 "userId":7,"email":"demo@klu.in",
                 "message":"Booking confirmed! Your PNR is ABCD1234",
                 "timestamp":"2026-12-30T08:50:00Z"}""";

        notificationService.handleBookingEvent(payload);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getUserId()).isEqualTo(7L);
        assertThat(saved.getEmail()).isEqualTo("demo@klu.in");
        assertThat(saved.getType()).isEqualTo("BOOKING_CONFIRMED");
        assertThat(saved.getBookingId()).isEqualTo(99L);
        assertThat(saved.getPnr()).isEqualTo("ABCD1234");
        assertThat(saved.isRead()).isFalse();
    }

    @Test
    void replayDoesNotDuplicateNotification() {
        when(notificationRepository.existsByEventKey("99:ABCD1234:BOOKING_CONFIRMED")).thenReturn(true);
        notificationService.handleBookingEvent("""
                {"userId":7,"bookingId":99,"pnr":"ABCD1234","type":"BOOKING_CONFIRMED"}""");
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void storageFailureReachesKafkaRetryHandler() {
        when(notificationRepository.save(any())).thenThrow(new IllegalStateException("database unavailable"));
        assertThatThrownBy(() -> notificationService.handleBookingEvent("""
                {"userId":7,"type":"BOOKING_CREATED"}"""))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void handleBookingEvent_badPayload_isDroppedNotThrown() {
        notificationService.handleBookingEvent("this is not json");

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void myNotifications_returnsOnlyOwnNotifications() {
        Notification mine = new Notification();
        mine.setId(1L);
        mine.setUserId(7L);
        mine.setType("BOOKING_CREATED");
        mine.setMessage("Booking created");
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(mine));

        List<NotificationResponse> result = notificationService.myNotifications(user);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).type()).isEqualTo("BOOKING_CREATED");
        verify(notificationRepository).findByUserIdOrderByCreatedAtDesc(7L);
    }

    @Test
    void markRead_ownNotification_setsRead() {
        Notification mine = new Notification();
        mine.setId(1L);
        mine.setUserId(7L);
        mine.setType("BOOKING_CREATED");
        mine.setMessage("Booking created");
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(mine));
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        NotificationResponse result = notificationService.markRead(user, 1L);

        assertThat(result.isRead()).isTrue();
    }

    @Test
    void markRead_otherPassengersNotification_throwsAccessDenied() {
        Notification other = new Notification();
        other.setId(2L);
        other.setUserId(8L);
        other.setType("BOOKING_CREATED");
        other.setMessage("Booking created");
        when(notificationRepository.findById(2L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> notificationService.markRead(user, 2L))
                .isInstanceOf(AccessDeniedException.class);
    }
}
