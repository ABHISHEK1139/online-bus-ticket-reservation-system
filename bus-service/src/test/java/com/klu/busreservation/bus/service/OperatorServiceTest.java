package com.klu.busreservation.bus.service;

import com.klu.busreservation.bus.dto.OperatorRequest;
import com.klu.busreservation.bus.dto.OperatorResponse;
import com.klu.busreservation.bus.entity.Operator;
import com.klu.busreservation.bus.repository.OperatorRepository;
import com.klu.busreservation.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OperatorServiceTest {

    @Mock
    private OperatorRepository repository;

    @InjectMocks
    private OperatorService service;

    @Test
    void createSavesOperator() {
        when(repository.save(any(Operator.class))).thenAnswer(inv -> {
            Operator operator = inv.getArgument(0);
            operator.setId(1L);
            return operator;
        });

        OperatorResponse response = service.create(
                new OperatorRequest("APSRTC", "support@apsrtc.example.in", "0866-2570001"));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("APSRTC");
    }

    @Test
    void deleteThrowsNotFoundForMissingOperator() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(9L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Operator not found with id 9");
    }

    @Test
    void deleteRemovesExistingOperator() {
        Operator existing = new Operator("TSRTC", "support@tsrtc.example.in", "040-23450002");
        existing.setId(2L);
        when(repository.findById(2L)).thenReturn(Optional.of(existing));

        service.delete(2L);

        verify(repository).delete(existing);
    }
}
