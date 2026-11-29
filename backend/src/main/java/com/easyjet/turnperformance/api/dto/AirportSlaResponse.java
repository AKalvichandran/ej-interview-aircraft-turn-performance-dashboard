package com.easyjet.turnperformance.api.dto;

import com.easyjet.turnperformance.domain.AirportSla;

/**
 * JSON shape for GET /api/airports/slas (per docs/api-contract.md).
 */
public record AirportSlaResponse(String airportCode, int targetTurnMinutes) {

    public static AirportSlaResponse from(AirportSla sla) {
        return new AirportSlaResponse(sla.airportCode(), sla.targetTurnMinutes());
    }
}
