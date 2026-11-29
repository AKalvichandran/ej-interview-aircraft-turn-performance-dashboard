package com.easyjet.turnperformance.service.mapper;

import com.easyjet.turnperformance.api.dto.AirportSummaryDto;
import com.easyjet.turnperformance.api.dto.AirportsPerformanceResponse;
import com.easyjet.turnperformance.api.dto.DailyPerformanceDto;
import com.easyjet.turnperformance.domain.AirportPerformanceSummary;
import com.easyjet.turnperformance.domain.DailyPerformanceSummary;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PerformanceMapperTest {

    private final PerformanceMapper mapper = new PerformanceMapper();

    @Test
    void toAirportsPerformanceResponseMapsRangeAndSummaries() {
        AirportPerformanceSummary summary = new AirportPerformanceSummary(
                "LGW",
                2,
                40.0,
                1,
                1,
                50.0,
                List.of(new DailyPerformanceSummary(LocalDate.parse("2026-08-03"), 2, 40.0, 50.0)));

        AirportsPerformanceResponse response = mapper.toAirportsPerformanceResponse(
                LocalDate.parse("2026-08-03"),
                LocalDate.parse("2026-08-09"),
                List.of(summary));

        assertEquals("2026-08-03", response.from());
        assertEquals("2026-08-09", response.to());
        assertEquals(1, response.airports().size());

        AirportSummaryDto airport = response.airports().get(0);
        assertEquals("LGW", airport.airportCode());
        assertEquals(2, airport.turnCount());
        assertEquals(40.0, airport.averageTurnMinutes());
        assertEquals(1, airport.turnsMeetingSla());
        assertEquals(1, airport.turnsMissingSla());
        assertEquals(50.0, airport.slaCompliancePercentage());
        assertEquals(List.of(new DailyPerformanceDto("2026-08-03", 2, 40.0, 50.0)), airport.dailyPerformance());
    }

    @Test
    void toAirportsPerformanceResponseMapsEmptySummaries() {
        AirportsPerformanceResponse response = mapper.toAirportsPerformanceResponse(
                LocalDate.parse("2026-01-01"),
                LocalDate.parse("2026-01-02"),
                List.of());

        assertEquals("2026-01-01", response.from());
        assertEquals("2026-01-02", response.to());
        assertEquals(List.of(), response.airports());
    }
}
