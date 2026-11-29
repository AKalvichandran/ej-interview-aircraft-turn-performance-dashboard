package com.easyjet.turnperformance.service;

import com.easyjet.turnperformance.api.dto.AirportsPerformanceResponse;
import com.easyjet.turnperformance.api.exception.InvalidDateRangeException;
import com.easyjet.turnperformance.domain.AirportPerformanceSummary;
import com.easyjet.turnperformance.domain.DailyPerformanceSummary;
import com.easyjet.turnperformance.domain.Turn;
import com.easyjet.turnperformance.repository.TurnRepository;
import com.easyjet.turnperformance.service.mapper.PerformanceMapper;
import com.easyjet.turnperformance.validation.DateRangeValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TurnQueryServiceTest {

    @Mock
    private TurnRepository turnRepository;

    @Mock
    private PerformanceAggregator performanceAggregator;

    private TurnQueryService turnQueryService;

    @BeforeEach
    void setUp() {
        turnQueryService = new TurnQueryService(
                turnRepository,
                performanceAggregator,
                new DateRangeValidator(),
                new PerformanceMapper());
    }

    @Test
    void getAirportsPerformanceUsesInclusiveDateFilterAndAggregator() {
        List<Turn> turns = List.of(new Turn(
                "EZY8101",
                "LGW",
                LocalDateTime.parse("2026-08-03T06:02:00"),
                LocalDateTime.parse("2026-08-03T06:36:00"),
                34,
                40,
                true,
                List.of()));

        when(turnRepository.findByArrivalDateBetween(LocalDate.parse("2026-08-03"), LocalDate.parse("2026-08-03")))
                .thenReturn(turns);
        when(performanceAggregator.summarizeByAirport(turns)).thenReturn(List.of(
                new AirportPerformanceSummary("LGW", 1, 34.0, 1, 0, 100.0, List.of())));

        AirportsPerformanceResponse response = turnQueryService.getAirportsPerformance("2026-08-03", "2026-08-03");

        assertEquals("2026-08-03", response.from());
        assertEquals(1, response.airports().size());
        assertEquals("LGW", response.airports().get(0).airportCode());
        assertEquals(34.0, response.airports().get(0).averageTurnMinutes());
    }

    @Test
    void getAirportsPerformanceMapsDailyPerformanceRows() {
        List<Turn> turns = List.of();
        when(turnRepository.findByArrivalDateBetween(LocalDate.parse("2026-08-03"), LocalDate.parse("2026-08-09")))
                .thenReturn(turns);
        when(performanceAggregator.summarizeByAirport(turns)).thenReturn(List.of(
                new AirportPerformanceSummary(
                        "LGW",
                        2,
                        40.0,
                        1,
                        1,
                        50.0,
                        List.of(new DailyPerformanceSummary(LocalDate.parse("2026-08-03"), 2, 40.0, 50.0)))));

        AirportsPerformanceResponse response = turnQueryService.getAirportsPerformance("2026-08-03", "2026-08-09");

        assertEquals(1, response.airports().get(0).dailyPerformance().size());
        assertEquals("2026-08-03", response.airports().get(0).dailyPerformance().get(0).date());
        assertEquals(50.0, response.airports().get(0).dailyPerformance().get(0).slaCompliancePercentage());
    }

    @Test
    void getAirportsPerformanceRejectsInvalidDateRange() {
        assertThrows(
                InvalidDateRangeException.class,
                () -> turnQueryService.getAirportsPerformance("bad", "2026-08-09"));

        verifyNoInteractions(turnRepository, performanceAggregator);
    }

    @Test
    void getAirportsPerformanceRejectsInvertedDateRange() {
        assertThrows(
                InvalidDateRangeException.class,
                () -> turnQueryService.getAirportsPerformance("2026-08-09", "2026-08-03"));

        verifyNoInteractions(turnRepository, performanceAggregator);
    }
}
