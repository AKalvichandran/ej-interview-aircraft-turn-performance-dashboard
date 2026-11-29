package com.easyjet.turnperformance.service.mapper;

import com.easyjet.turnperformance.api.dto.AirportSummaryDto;
import com.easyjet.turnperformance.api.dto.DailyPerformanceDto;
import com.easyjet.turnperformance.api.dto.AirportsPerformanceResponse;
import com.easyjet.turnperformance.domain.AirportPerformanceSummary;
import com.easyjet.turnperformance.domain.DailyPerformanceSummary;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Maps performance domain summaries to API DTOs.
 */
@Component
public class PerformanceMapper {

    /**
     * Builds the airports performance response for an inclusive date range.
     */
    public AirportsPerformanceResponse toAirportsPerformanceResponse(
            LocalDate from,
            LocalDate to,
            List<AirportPerformanceSummary> summaries) {
        List<AirportSummaryDto> airports = summaries.stream()
                .map(this::toAirportSummaryDto)
                .toList();
        return new AirportsPerformanceResponse(from.toString(), to.toString(), airports);
    }

    /**
     * Maps one airport summary, including its daily performance rows.
     */
    public AirportSummaryDto toAirportSummaryDto(AirportPerformanceSummary summary) {
        List<DailyPerformanceDto> daily = summary.dailyPerformance().stream()
                .map(this::toDailyPerformanceDto)
                .toList();

        return new AirportSummaryDto(
                summary.airportCode(),
                summary.turnCount(),
                summary.averageTurnMinutes(),
                summary.turnsMeetingSla(),
                summary.turnsMissingSla(),
                summary.slaCompliancePercentage(),
                daily);
    }

    /**
     * Maps one daily performance row.
     */
    public DailyPerformanceDto toDailyPerformanceDto(DailyPerformanceSummary day) {
        return new DailyPerformanceDto(
                day.date().toString(),
                day.turnCount(),
                day.averageTurnMinutes(),
                day.slaCompliancePercentage());
    }
}
