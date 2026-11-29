package com.easyjet.turnperformance.service;

import com.easyjet.turnperformance.domain.AirportSla;
import com.easyjet.turnperformance.domain.EventState;
import com.easyjet.turnperformance.domain.EventType;
import com.easyjet.turnperformance.domain.Operation;
import com.easyjet.turnperformance.domain.Turn;
import com.easyjet.turnperformance.domain.TurnEvent;
import com.easyjet.turnperformance.domain.TurnKey;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Builds complete {@link Turn} objects from raw lifecycle events.
 *
 * <p>A turn is identified by flight number + airport + local calendar date.
 * Incomplete turns (missing arrival or departure) are skipped.
 */
@Component
public class TurnReconstructor {

    private static final List<EventType> OPERATION_ORDER = List.of(
            EventType.AIRCRAFT_UNLOADING,
            EventType.AIRCRAFT_CLEANING,
            EventType.AIRCRAFT_LOADING,
            EventType.DEPARTURE_PREPARATION);

    private final TurnCalculator turnCalculator;

    public TurnReconstructor(TurnCalculator turnCalculator) {
        this.turnCalculator = turnCalculator;
    }

    /**
     * Reconstructs turns from events and attaches each airport's SLA target.
     *
     * <ol>
     *   <li>Group events by flight, airport, and date</li>
     *   <li>Build one turn per group when arrival and departure exist</li>
     *   <li>Sort by airport, arrival time, then flight number</li>
     * </ol>
     *
     * @param events      raw turn lifecycle events
     * @param slasByCode  airport code → SLA (used for target minutes and metSla)
     * @return immutable list of complete turns
     */
    public List<Turn> reconstruct(List<TurnEvent> events, Map<String, AirportSla> slasByCode) {
        Map<TurnKey, List<TurnEvent>> grouped = new LinkedHashMap<>();
        for (TurnEvent event : events) {
            TurnKey key = new TurnKey(
                    event.flightNumber(),
                    event.airportCode(),
                    event.eventDateTime().toLocalDate());
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(event);
        }

        List<Turn> turns = new ArrayList<>();
        for (Map.Entry<TurnKey, List<TurnEvent>> entry : grouped.entrySet()) {
            buildTurn(entry.getKey(), entry.getValue(), slasByCode).ifPresent(turns::add);
        }
        turns.sort(Comparator
                .comparing(Turn::airportCode)
                .thenComparing(Turn::arrivalDateTime)
                .thenComparing(Turn::flightNumber));
        return List.copyOf(turns);
    }

    /**
     * Builds a single turn for one flight/airport/date group.
     *
     * @return empty if SLA is missing, or arrival/departure is missing
     */
    private Optional<Turn> buildTurn(TurnKey key, List<TurnEvent> events, Map<String, AirportSla> slasByCode) {
        AirportSla sla = slasByCode.get(key.airportCode());
        if (sla == null) {
            return Optional.empty();
        }

        Optional<LocalDateTime> arrival = findMilestone(events, EventType.AIRCRAFT_ARRIVAL);
        Optional<LocalDateTime> departure = findMilestone(events, EventType.AIRCRAFT_DEPARTURE);
        if (arrival.isEmpty() || departure.isEmpty()) {
            return Optional.empty();
        }

        List<Operation> operations = new ArrayList<>();
        for (EventType operationType : OPERATION_ORDER) {
            buildOperation(events, operationType).ifPresent(operations::add);
        }

        long totalMinutes = turnCalculator.minutesBetween(arrival.get(), departure.get());
        boolean metSla = turnCalculator.metSla(totalMinutes, sla.targetTurnMinutes());

        return Optional.of(new Turn(
                key.flightNumber(),
                key.airportCode(),
                arrival.get(),
                departure.get(),
                totalMinutes,
                sla.targetTurnMinutes(),
                metSla,
                List.copyOf(operations)));
    }

    /**
     * Finds the COMPLETED timestamp for a milestone event
     * (aircraftArrival or aircraftDeparture).
     */
    private Optional<LocalDateTime> findMilestone(List<TurnEvent> events, EventType type) {
        return findTimestamp(events, type, EventState.COMPLETED);
    }

    /**
     * Builds one timed operation (unload/clean/load/prep) from its STARTED and COMPLETED events.
     * Returns empty when either is missing.
     */
    private Optional<Operation> buildOperation(List<TurnEvent> events, EventType type) {
        Optional<LocalDateTime> startedAt = findTimestamp(events, type, EventState.STARTED);
        Optional<LocalDateTime> completedAt = findTimestamp(events, type, EventState.COMPLETED);
        if (startedAt.isEmpty() || completedAt.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new Operation(
                type,
                startedAt.get(),
                completedAt.get(),
                turnCalculator.minutesBetween(startedAt.get(), completedAt.get())));
    }

    private Optional<LocalDateTime> findTimestamp(List<TurnEvent> events, EventType type, EventState state) {
        return events.stream()
                .filter(event -> event.eventType() == type && event.state() == state)
                .map(TurnEvent::eventDateTime)
                .findFirst();
    }
}
