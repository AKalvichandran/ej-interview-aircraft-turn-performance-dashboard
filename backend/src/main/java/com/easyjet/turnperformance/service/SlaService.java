package com.easyjet.turnperformance.service;

import com.easyjet.turnperformance.api.dto.AirportSlaResponse;
import com.easyjet.turnperformance.repository.AirportSlaRepository;
import com.easyjet.turnperformance.service.mapper.AirportSlaMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Exposes airport SLA definitions as API DTOs. Does not know about HTTP.
 */
@Service
public class SlaService {

    private final AirportSlaRepository airportSlaRepository;
    private final AirportSlaMapper airportSlaMapper;

    public SlaService(AirportSlaRepository airportSlaRepository, AirportSlaMapper airportSlaMapper) {
        this.airportSlaRepository = airportSlaRepository;
        this.airportSlaMapper = airportSlaMapper;
    }

    public List<AirportSlaResponse> getAllAirportSlas() {
        return airportSlaMapper.toResponseList(airportSlaRepository.getAllAirportSlas());
    }
}
