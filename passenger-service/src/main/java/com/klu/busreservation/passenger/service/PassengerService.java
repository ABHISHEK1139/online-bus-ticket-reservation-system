package com.klu.busreservation.passenger.service;

import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.passenger.dto.PassengerProfileResponse;
import com.klu.busreservation.passenger.dto.UpdatePassengerRequest;
import com.klu.busreservation.passenger.entity.PassengerProfile;
import com.klu.busreservation.passenger.repository.PassengerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PassengerService {

    private final PassengerProfileRepository repository;

    public PassengerService(PassengerProfileRepository repository) {
        this.repository = repository;
    }

    /**
     * Returns the caller's profile, auto-creating an empty one from the JWT
     * claims (userId, name, email) on first access.
     */
    @Transactional
    public PassengerProfileResponse getOrCreateMe(AuthenticatedUser user) {
        PassengerProfile profile = repository.findById(user.userId())
                .orElseGet(() -> repository.save(
                        new PassengerProfile(user.userId(), user.name(), user.email())));
        return PassengerProfileResponse.from(profile);
    }

    @Transactional
    public PassengerProfileResponse updateMe(AuthenticatedUser user, UpdatePassengerRequest request) {
        PassengerProfile profile = repository.findById(user.userId())
                .orElseGet(() -> new PassengerProfile(user.userId(), user.name(), user.email()));
        profile.setName(request.name());
        profile.setPhone(request.phone());
        profile.setAge(request.age());
        profile.setGender(request.gender());
        profile.setAddress(request.address());
        return PassengerProfileResponse.from(repository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<PassengerProfileResponse> listAll() {
        return repository.findAll().stream()
                .map(PassengerProfileResponse::from)
                .toList();
    }
}
