package com.easyjet.turnperformance.api;

import com.easyjet.turnperformance.api.dto.AirportSlaResponse;
import com.easyjet.turnperformance.api.dto.AirportsPerformanceResponse;
import com.easyjet.turnperformance.service.SlaService;
import com.easyjet.turnperformance.service.TurnQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * HTTP adapter for airport SLA and performance endpoints.
 * Delegates business work to services; no calculation or mapping here.
 */
@RestController
@RequestMapping("/api/airports")
public class AirportController {

    private final SlaService slaService;
    private final TurnQueryService turnQueryService;

    public AirportController(SlaService slaService, TurnQueryService turnQueryService) {
        this.slaService = slaService;
        this.turnQueryService = turnQueryService;
    }

    /**
     * GET /api/airports/slas
     */
    @GetMapping("/slas")
    public ResponseEntity<List<AirportSlaResponse>> getAirportSlas() {
        return ResponseEntity.ok(slaService.getAllAirportSlas());
    }

    /**
     * GET /api/airports/performance?from=YYYY-MM-DD&to=YYYY-MM-DD
     */
    @GetMapping("/performance")
    public ResponseEntity<AirportsPerformanceResponse> getAirportsPerformance(
            @RequestParam("from") String from,
            @RequestParam("to") String to) {
        return ResponseEntity.ok(turnQueryService.getAirportsPerformance(from, to));
    }

    /**
     * GET /api/airports/{airportCode}/performance?from=YYYY-MM-DD&to=YYYY-MM-DD
     */
    @GetMapping("/{airportCode}/performance")
    public ResponseEntity<?> getAirportPerformance(
            @PathVariable("airportCode") String airportCode,
            @RequestParam("from") String from,
            @RequestParam("to") String to) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
