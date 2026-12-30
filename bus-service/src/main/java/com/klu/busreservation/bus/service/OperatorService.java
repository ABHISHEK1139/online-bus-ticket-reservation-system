package com.klu.busreservation.bus.service;

import com.klu.busreservation.bus.dto.OperatorRequest;
import com.klu.busreservation.bus.dto.OperatorResponse;
import com.klu.busreservation.bus.entity.Operator;
import com.klu.busreservation.bus.repository.OperatorRepository;
import com.klu.busreservation.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OperatorService {

    private final OperatorRepository repository;

    public OperatorService(OperatorRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<OperatorResponse> listAll() {
        return repository.findAll().stream().map(OperatorResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OperatorResponse getById(Long id) {
        return OperatorResponse.from(findOrThrow(id));
    }

    @Transactional
    public OperatorResponse create(OperatorRequest request) {
        return OperatorResponse.from(repository.save(request.toEntity()));
    }

    @Transactional
    public OperatorResponse update(Long id, OperatorRequest request) {
        Operator operator = findOrThrow(id);
        operator.setName(request.name());
        operator.setContactEmail(request.contactEmail());
        operator.setPhone(request.phone());
        return OperatorResponse.from(repository.save(operator));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    private Operator findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Operator not found with id " + id));
    }
}
