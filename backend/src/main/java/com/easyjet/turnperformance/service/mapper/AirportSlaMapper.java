package com.easyjet.turnperformance.service.mapper;

import com.easyjet.turnperformance.api.dto.AirportSlaResponse;
import com.easyjet.turnperformance.domain.AirportSla;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Maps {@link AirportSla} domain models to API DTOs.
 */
@Component
public class AirportSlaMapper {

    public List<AirportSlaResponse> toResponseList(List<AirportSla> slas) {
        return slas.stream().map(this::toResponse).toList();
    }

    public AirportSlaResponse toResponse(AirportSla sla) {
        return new AirportSlaResponse(sla.airportCode(), sla.targetTurnMinutes());
    }
}
