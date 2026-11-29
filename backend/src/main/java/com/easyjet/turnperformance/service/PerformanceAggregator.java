package com.easyjet.turnperformance.service;

import com.easyjet.turnperformance.domain.AirportPerformanceSummary;
import com.easyjet.turnperformance.domain.DailyPerformanceSummary;
import com.easyjet.turnperformance.domain.Turn;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Shared KPI aggregation for multi-airport and single-airport performance views.
 *
 * <p>Computes turn counts, average duration, SLA compliance, and daily breakdowns
 * from a list of reconstructed {@link Turn}s.
 */
@Component
public class PerformanceAggregator {

    /**
     * Groups turns by airport and summarizes each, sorted by airport code.
     *
     * @param turns turns across one or more airports (typically date-filtered)
     * @return one {@link AirportPerformanceSummary} per airport present in {@code turns}
     */
    public List<AirportPerformanceSummary> summarizeByAirport(List<Turn> turns) {
        Map<String, List<Turn>> turnsByAirport = new LinkedHashMap<>();
        for (Turn turn : turns) {
            turnsByAirport
                    .computeIfAbsent(turn.airportCode(), ignored -> new ArrayList<>())
                    .add(turn);
        }

        List<String> airportCodes = new ArrayList<>(turnsByAirport.keySet());
        airportCodes.sort(String::compareTo);

        List<AirportPerformanceSummary> summaries = new ArrayList<>();
        for (String airportCode : airportCodes) {
            summaries.add(summarizeAirport(airportCode, turnsByAirport.get(airportCode)));
        }
        return List.copyOf(summaries);
    }

    /**
     * Summarizes performance for a single airport.
     *
     * @param airportCode airport IATA code
     * @param turns       turns already filtered to that airport (and date range)
     * @return KPI summary including per-day performance; empty metrics when {@code turns} is empty
     */
    public AirportPerformanceSummary summarizeAirport(String airportCode, List<Turn> turns) {
        int turnCount = turns.size();
        if (turnCount == 0) {
            return emptySummary(airportCode);
        }

        int turnsMeetingSla = (int) turns.stream().filter(Turn::metSla).count();
        double averageTurnMinutes = turns.stream()
                .mapToLong(Turn::totalTurnMinutes)
                .average()
                .orElse(0.0);
        double slaCompliancePercentage = (turnsMeetingSla * 100.0) / turnCount;

        return new AirportPerformanceSummary(
                airportCode,
                turnCount,
                averageTurnMinutes,
                turnsMeetingSla,
                turnCount - turnsMeetingSla,
                slaCompliancePercentage,
                buildDailyPerformance(turns));
    }

    /** Zeroed summary used when an airport has no turns in range. */
    private AirportPerformanceSummary emptySummary(String airportCode) {
        return new AirportPerformanceSummary(airportCode, 0, 0.0, 0, 0, 0.0, List.of());
    }

    /**
     * Builds daily KPI rows grouped by arrival date, sorted chronologically.
     */
    private List<DailyPerformanceSummary> buildDailyPerformance(List<Turn> turns) {
        Map<LocalDate, List<Turn>> byDate = turns.stream()
                .collect(Collectors.groupingBy(Turn::arrivalDate, LinkedHashMap::new, Collectors.toList()));

        return byDate.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> toDailySummary(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(DailyPerformanceSummary::date))
                .toList();
    }

    /**
     * KPI row for one calendar day: turn count, average minutes, SLA compliance %.
     */
    private DailyPerformanceSummary toDailySummary(LocalDate date, List<Turn> dayTurns) {
        int turnCount = dayTurns.size();
        double average = dayTurns.stream().mapToLong(Turn::totalTurnMinutes).average().orElse(0.0);
        long meeting = dayTurns.stream().filter(Turn::metSla).count();
        double compliance = turnCount == 0 ? 0.0 : (meeting * 100.0) / turnCount;
        return new DailyPerformanceSummary(date, turnCount, average, compliance);
    }
}
