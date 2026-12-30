package com.klu.busreservation.bus.controller;

import com.klu.busreservation.bus.dto.BusRequest;
import com.klu.busreservation.bus.dto.BusResponse;
import com.klu.busreservation.bus.service.BusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/buses")
@Tag(name = "Buses", description = "Bus management")
public class BusController {

    private final BusService service;

    public BusController(BusService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List buses, optionally filtered by operatorId (public)")
    public List<BusResponse> listAll(@RequestParam(required = false) Long operatorId) {
        return service.listAll(operatorId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get bus by id (public)")
    public BusResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    @Operation(summary = "Create bus (ADMIN)")
    public ResponseEntity<BusResponse> create(@Valid @RequestBody BusRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update bus (ADMIN)")
    public BusResponse update(@PathVariable Long id, @Valid @RequestBody BusRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete bus (ADMIN)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
