package com.easyjet.turnperformance.service;

import com.easyjet.turnperformance.api.dto.AirportsPerformanceResponse;
import com.easyjet.turnperformance.service.mapper.PerformanceMapper;
import com.easyjet.turnperformance.domain.Turn;
import com.easyjet.turnperformance.repository.TurnRepository;
import com.easyjet.turnperformance.validation.DateRangeValidator;
import com.easyjet.turnperformance.validation.DateRangeValidator.DateRange;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Date-range queries and response assembly for performance endpoints.
 */
@Service
public class TurnQueryService {

    private final TurnRepository turnRepository;
    private final PerformanceAggregator performanceAggregator;
    private final DateRangeValidator dateRangeValidator;
    private final PerformanceMapper performanceMapper;

    public TurnQueryService(
            TurnRepository turnRepository,
            PerformanceAggregator performanceAggregator,
            DateRangeValidator dateRangeValidator,
            PerformanceMapper performanceMapper) {
        this.turnRepository = turnRepository;
        this.performanceAggregator = performanceAggregator;
        this.dateRangeValidator = dateRangeValidator;
        this.performanceMapper = performanceMapper;
    }

    public AirportsPerformanceResponse getAirportsPerformance(String from, String to) {
        DateRange dateRange = dateRangeValidator.validateInclusiveRange(from, to);

        List<Turn> turns = turnRepository.findByArrivalDateBetween(dateRange.from(), dateRange.to());
        return performanceMapper.toAirportsPerformanceResponse(
                dateRange.from(),
                dateRange.to(),
                performanceAggregator.summarizeByAirport(turns));
    }
}
