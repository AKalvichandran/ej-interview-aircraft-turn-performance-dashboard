package com.easyjet.turnperformance.api;

import com.easyjet.turnperformance.api.dto.AirportSlaResponse;
import com.easyjet.turnperformance.service.SlaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * HTTP adapter for airport SLA and performance endpoints.
 * Delegates business work to services; no calculation here.
 */
@RestController
@RequestMapping("/api/airports")
public class AirportController {

    private final SlaService slaService;

    public AirportController(SlaService slaService) {
        this.slaService = slaService;
    }

    /**
     * GET /api/airports/slas
     */
    @GetMapping("/slas")
    public ResponseEntity<List<AirportSlaResponse>> getAirportSlas() {
        List<AirportSlaResponse> body = slaService.getAll().stream()
                .map(AirportSlaResponse::from)
                .toList();
        return ResponseEntity.ok(body);
    }

    /**
     * GET /api/airports/performance?from=YYYY-MM-DD&to=YYYY-MM-DD
     */
    @GetMapping("/performance")
    public ResponseEntity<?> getNetworkPerformance(
            @RequestParam("from") String from,
            @RequestParam("to") String to) {
        throw new UnsupportedOperationException("Not implemented");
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
