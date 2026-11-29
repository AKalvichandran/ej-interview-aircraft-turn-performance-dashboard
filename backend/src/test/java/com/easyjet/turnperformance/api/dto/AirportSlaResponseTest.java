package com.easyjet.turnperformance.api.dto;

import com.easyjet.turnperformance.domain.AirportSla;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AirportSlaResponseTest {

    @Test
    void fromMapsDomainFieldsToResponse() {
        AirportSla sla = new AirportSla("BRS", 38);

        AirportSlaResponse response = AirportSlaResponse.from(sla);

        assertEquals("BRS", response.airportCode());
        assertEquals(38, response.targetTurnMinutes());
    }
}
