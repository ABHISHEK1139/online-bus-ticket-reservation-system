package com.klu.busreservation.bus.service;

import com.klu.busreservation.bus.dto.BusRequest;
import com.klu.busreservation.bus.dto.BusResponse;
import com.klu.busreservation.bus.entity.Bus;
import com.klu.busreservation.bus.repository.BusRepository;
import com.klu.busreservation.bus.repository.OperatorRepository;
import com.klu.busreservation.common.exception.BadRequestException;
import com.klu.busreservation.common.exception.ConflictException;
import com.klu.busreservation.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BusService {

    private final BusRepository busRepository;
    private final OperatorRepository operatorRepository;

    public BusService(BusRepository busRepository, OperatorRepository operatorRepository) {
        this.busRepository = busRepository;
        this.operatorRepository = operatorRepository;
    }

    @Transactional(readOnly = true)
    public List<BusResponse> listAll(Long operatorId) {
        List<Bus> buses = operatorId == null
                ? busRepository.findAll()
                : busRepository.findByOperatorId(operatorId);
        return buses.stream().map(BusResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BusResponse getById(Long id) {
        return BusResponse.from(findOrThrow(id));
    }

    @Transactional
    public BusResponse create(BusRequest request) {
        requireOperator(request.operatorId());
        if (busRepository.existsByBusNumber(request.busNumber())) {
            throw new ConflictException("Bus number " + request.busNumber() + " already exists");
        }
        return BusResponse.from(busRepository.save(request.toEntity()));
    }

    @Transactional
    public BusResponse update(Long id, BusRequest request) {
        Bus bus = findOrThrow(id);
        requireOperator(request.operatorId());
        if (busRepository.existsByBusNumberAndIdNot(request.busNumber(), id)) {
            throw new ConflictException("Bus number " + request.busNumber() + " already exists");
        }
        bus.setOperatorId(request.operatorId());
        bus.setBusNumber(request.busNumber());
        bus.setBusType(request.busType());
        bus.setTotalSeats(request.totalSeats());
        bus.setAmenities(request.amenities());
        return BusResponse.from(busRepository.save(bus));
    }

    @Transactional
    public void delete(Long id) {
        busRepository.delete(findOrThrow(id));
    }

    private Bus findOrThrow(Long id) {
        return busRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with id " + id));
    }

    private void requireOperator(Long operatorId) {
        if (!operatorRepository.existsById(operatorId)) {
            throw new BadRequestException("Operator not found with id " + operatorId);
        }
    }
}
