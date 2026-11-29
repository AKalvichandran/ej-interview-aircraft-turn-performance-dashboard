package com.easyjet.turnperformance.api.dto;

import java.util.List;

public record AirportsPerformanceResponse(
        String from,
        String to,
        List<AirportSummaryDto> airports) {
}
