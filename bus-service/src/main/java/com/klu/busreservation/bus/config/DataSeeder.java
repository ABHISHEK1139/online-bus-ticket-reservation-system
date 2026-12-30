package com.klu.busreservation.bus.config;

import com.klu.busreservation.bus.entity.Bus;
import com.klu.busreservation.bus.entity.BusType;
import com.klu.busreservation.bus.entity.Operator;
import com.klu.busreservation.bus.repository.BusRepository;
import com.klu.busreservation.bus.repository.OperatorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds 2 operators and 4 buses on a fresh database. Rows are saved in order
 * into empty tables so identity generation yields operator ids 1-2 and bus
 * ids 1-4, which route-service schedules reference by busId.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final OperatorRepository operatorRepository;
    private final BusRepository busRepository;

    public DataSeeder(OperatorRepository operatorRepository, BusRepository busRepository) {
        this.operatorRepository = operatorRepository;
        this.busRepository = busRepository;
    }

    @Override
    public void run(String... args) {
        if (operatorRepository.count() == 0) {
            operatorRepository.saveAll(List.of(
                    new Operator("APSRTC", "support@apsrtc.example.in", "0866-2570001"),
                    new Operator("TSRTC", "support@tsrtc.example.in", "040-23450002")));
            log.info("Seeded 2 operators");
        }
        if (busRepository.count() == 0) {
            busRepository.saveAll(List.of(
                    new Bus(1L, "AP39Z1001", BusType.AC_SEATER, 40,
                            "WiFi, Charging Point, Water Bottle"),
                    new Bus(1L, "AP39Z1002", BusType.AC_SLEEPER, 36,
                            "Blanket, Charging Point, Reading Light"),
                    new Bus(2L, "TS09Z2001", BusType.NON_AC_SEATER, 45,
                            "Push-back Seats"),
                    new Bus(2L, "TS09Z2002", BusType.VOLVO, 30,
                            "WiFi, Charging Point, Snacks, Blanket")));
            log.info("Seeded 4 buses");
        }
    }
}
