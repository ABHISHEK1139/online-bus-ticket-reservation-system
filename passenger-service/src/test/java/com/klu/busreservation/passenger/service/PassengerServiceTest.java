package com.klu.busreservation.passenger.service;

import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.passenger.dto.PassengerProfileResponse;
import com.klu.busreservation.passenger.dto.UpdatePassengerRequest;
import com.klu.busreservation.passenger.entity.PassengerProfile;
import com.klu.busreservation.passenger.repository.PassengerProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PassengerServiceTest {

    @Mock
    private PassengerProfileRepository repository;

    @InjectMocks
    private PassengerService service;

    private final AuthenticatedUser user =
            new AuthenticatedUser(7L, "demo@klu.in", "Demo User", "PASSENGER");

    @Test
    void getOrCreateMeAutoCreatesProfileFromJwtClaimsWhenAbsent() {
        when(repository.findById(7L)).thenReturn(Optional.empty());
        when(repository.save(any(PassengerProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        PassengerProfileResponse response = service.getOrCreateMe(user);

        assertThat(response.userId()).isEqualTo(7L);
        assertThat(response.name()).isEqualTo("Demo User");
        assertThat(response.email()).isEqualTo("demo@klu.in");
        assertThat(response.phone()).isNull();

        ArgumentCaptor<PassengerProfile> captor = ArgumentCaptor.forClass(PassengerProfile.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(7L);
    }

    @Test
    void getOrCreateMeReturnsExistingProfileWithoutSaving() {
        PassengerProfile existing = new PassengerProfile(7L, "Demo User", "demo@klu.in");
        existing.setPhone("9876543210");
        existing.setAge(21);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));

        PassengerProfileResponse response = service.getOrCreateMe(user);

        assertThat(response.phone()).isEqualTo("9876543210");
        assertThat(response.age()).isEqualTo(21);
        verify(repository, never()).save(any());
    }

    @Test
    void updateMeAppliesAllFields() {
        PassengerProfile existing = new PassengerProfile(7L, "Old Name", "demo@klu.in");
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(any(PassengerProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        PassengerProfileResponse response = service.updateMe(user,
                new UpdatePassengerRequest("New Name", "9123456780", 22, "MALE", "Vijayawada"));

        assertThat(response.name()).isEqualTo("New Name");
        assertThat(response.phone()).isEqualTo("9123456780");
        assertThat(response.age()).isEqualTo(22);
        assertThat(response.gender()).isEqualTo("MALE");
        assertThat(response.address()).isEqualTo("Vijayawada");
        assertThat(response.email()).isEqualTo("demo@klu.in");
    }

    @Test
    void listAllReturnsEveryProfile() {
        when(repository.findAll()).thenReturn(List.of(
                new PassengerProfile(1L, "Admin", "admin@klu.in"),
                new PassengerProfile(2L, "Demo", "demo@klu.in")));

        List<PassengerProfileResponse> all = service.listAll();

        assertThat(all).hasSize(2);
        assertThat(all.get(0).email()).isEqualTo("admin@klu.in");
        assertThat(all.get(1).email()).isEqualTo("demo@klu.in");
    }
}
