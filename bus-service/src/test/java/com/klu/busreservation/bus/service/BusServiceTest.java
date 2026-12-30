package com.klu.busreservation.bus.service;

import com.klu.busreservation.bus.dto.BusRequest;
import com.klu.busreservation.bus.dto.BusResponse;
import com.klu.busreservation.bus.entity.Bus;
import com.klu.busreservation.bus.entity.BusType;
import com.klu.busreservation.bus.repository.BusRepository;
import com.klu.busreservation.bus.repository.OperatorRepository;
import com.klu.busreservation.common.exception.BadRequestException;
import com.klu.busreservation.common.exception.ConflictException;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusServiceTest {

    @Mock
    private BusRepository busRepository;

    @Mock
    private OperatorRepository operatorRepository;

    @InjectMocks
    private BusService service;

    private final BusRequest request =
            new BusRequest(1L, "AP39Z1001", BusType.AC_SEATER, 40, "WiFi");

    @Test
    void createSavesBusWhenOperatorExistsAndNumberIsUnique() {
        when(operatorRepository.existsById(1L)).thenReturn(true);
        when(busRepository.existsByBusNumber("AP39Z1001")).thenReturn(false);
        when(busRepository.save(any(Bus.class))).thenAnswer(inv -> {
            Bus bus = inv.getArgument(0);
            bus.setId(1L);
            return bus;
        });

        BusResponse response = service.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.busNumber()).isEqualTo("AP39Z1001");
        assertThat(response.busType()).isEqualTo(BusType.AC_SEATER);
        assertThat(response.totalSeats()).isEqualTo(40);
    }

    @Test
    void createRejectsUnknownOperator() {
        when(operatorRepository.existsById(99L)).thenReturn(false);

        BusRequest bad = new BusRequest(99L, "AP39Z9999", BusType.VOLVO, 30, null);

        assertThatThrownBy(() -> service.create(bad))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Operator not found");
        verify(busRepository, never()).save(any());
    }

    @Test
    void createRejectsDuplicateBusNumber() {
        when(operatorRepository.existsById(1L)).thenReturn(true);
        when(busRepository.existsByBusNumber("AP39Z1001")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
        verify(busRepository, never()).save(any());
    }

    @Test
    void getByIdThrowsNotFoundForMissingBus() {
        when(busRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Bus not found with id 42");
    }

    @Test
    void updateAppliesChanges() {
        Bus existing = new Bus(1L, "AP39Z1001", BusType.AC_SEATER, 40, "WiFi");
        existing.setId(1L);
        when(busRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(operatorRepository.existsById(2L)).thenReturn(true);
        when(busRepository.existsByBusNumberAndIdNot("TS09Z2002", 1L)).thenReturn(false);
        when(busRepository.save(any(Bus.class))).thenAnswer(inv -> inv.getArgument(0));

        BusResponse response = service.update(1L,
                new BusRequest(2L, "TS09Z2002", BusType.VOLVO, 30, "Snacks"));

        assertThat(response.operatorId()).isEqualTo(2L);
        assertThat(response.busNumber()).isEqualTo("TS09Z2002");
        assertThat(response.busType()).isEqualTo(BusType.VOLVO);
        assertThat(response.totalSeats()).isEqualTo(30);
    }
}
