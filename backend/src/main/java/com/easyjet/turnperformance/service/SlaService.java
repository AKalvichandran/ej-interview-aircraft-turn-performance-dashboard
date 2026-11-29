package com.easyjet.turnperformance.service;

import com.easyjet.turnperformance.domain.AirportSla;
import com.easyjet.turnperformance.repository.AirportSlaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Exposes airport SLA definitions. Does not know about HTTP.
 */
@Service
public class SlaService {

    private final AirportSlaRepository airportSlaRepository;

    public SlaService(AirportSlaRepository airportSlaRepository) {
        this.airportSlaRepository = airportSlaRepository;
    }

    public List<AirportSla> getAll() {
        return airportSlaRepository.getAllAirportSlas();
    }
}
