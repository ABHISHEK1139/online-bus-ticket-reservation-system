package com.klu.busreservation.passenger.controller;

import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.passenger.dto.PassengerProfileResponse;
import com.klu.busreservation.passenger.dto.UpdatePassengerRequest;
import com.klu.busreservation.passenger.service.PassengerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/passengers")
@Tag(name = "Passengers", description = "Passenger profile management")
public class PassengerController {

    private final PassengerService service;

    public PassengerController(PassengerService service) {
        this.service = service;
    }

    @GetMapping("/me")
    @Operation(summary = "Get my profile (auto-created from JWT claims if absent)")
    public PassengerProfileResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.getOrCreateMe(user);
    }

    @PutMapping("/me")
    @Operation(summary = "Update my profile")
    public PassengerProfileResponse updateMe(@AuthenticationPrincipal AuthenticatedUser user,
                                             @Valid @RequestBody UpdatePassengerRequest request) {
        return service.updateMe(user, request);
    }

    @GetMapping
    @Operation(summary = "List all passenger profiles (ADMIN only)")
    public List<PassengerProfileResponse> listAll() {
        return service.listAll();
    }
}
