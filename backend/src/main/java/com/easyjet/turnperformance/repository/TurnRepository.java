package com.easyjet.turnperformance.repository;

import com.easyjet.turnperformance.config.DataPathProperties;
import com.easyjet.turnperformance.domain.Turn;
import com.easyjet.turnperformance.domain.TurnEvent;
import com.easyjet.turnperformance.service.TurnReconstructor;
import com.easyjet.turnperformance.parser.TurnEventJsonParser;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * File-backed repository of reconstructed aircraft turns.
 */
@Repository
public class TurnRepository {

    private final DataPathProperties dataPathProperties;
    private final AirportSlaRepository airportSlaRepository;
    private final TurnReconstructor turnReconstructor;
    private final TurnEventJsonParser parser = new TurnEventJsonParser();

    private List<Turn> turns = List.of();

    public TurnRepository(
            DataPathProperties dataPathProperties,
            AirportSlaRepository airportSlaRepository,
            TurnReconstructor turnReconstructor) {
        this.dataPathProperties = dataPathProperties;
        this.airportSlaRepository = airportSlaRepository;
        this.turnReconstructor = turnReconstructor;
    }

    public synchronized void load() {
        Path path = Path.of(dataPathProperties.getEventsPath()).toAbsolutePath().normalize();
        try {
            // 1) Read raw events from JSON
            List<TurnEvent> events = parser.parse(Files.readString(path));
            // 2) Build turns and attach each airport's SLA target
            this.turns = turnReconstructor.reconstruct(
                    events,
                    airportSlaRepository.getSlasByAirportCode());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read turn events file: " + path, ex);
        }
    }

    public List<Turn> findByArrivalDateBetween(LocalDate from, LocalDate to) {
        return turns.stream()
                .filter(turn -> isArrivalWithinRange(turn, from, to))
                .toList();
    }

    public List<Turn> getAllTurns() {
        return turns;
    }

    private boolean isArrivalWithinRange(Turn turn, LocalDate from, LocalDate to) {
        LocalDate arrivalDate = turn.arrivalDate();
        return !arrivalDate.isBefore(from) && !arrivalDate.isAfter(to);
    }
}
