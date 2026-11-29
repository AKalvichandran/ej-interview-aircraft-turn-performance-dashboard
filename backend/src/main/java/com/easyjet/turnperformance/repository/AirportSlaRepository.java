package com.easyjet.turnperformance.repository;

import com.easyjet.turnperformance.config.DataPathProperties;
import com.easyjet.turnperformance.domain.AirportSla;
import com.easyjet.turnperformance.parser.SlaMarkdownParser;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data access for airport SLA definitions (file-backed, in-memory cache).
 */
@Repository
public class AirportSlaRepository {

    private final DataPathProperties dataPathProperties;
    private final SlaMarkdownParser parser = new SlaMarkdownParser();

    private List<AirportSla> slas = List.of();
    private Map<String, AirportSla> slasByAirportCode = Map.of();

    public AirportSlaRepository(DataPathProperties dataPathProperties) {
        this.dataPathProperties = dataPathProperties;
    }

    /**
     * Loads SLAs from the configured markdown file into memory.
     */
    public synchronized void load() {
        Path path = Path.of(dataPathProperties.getSlasPath()).toAbsolutePath().normalize();
        try {
            String markdown = Files.readString(path);
            cacheSlas(parser.parse(markdown));
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read SLA file: " + path, ex);
        }
    }

    public List<AirportSla> getAllAirportSlas() {
        return slas;
    }

    /**
     * SLA lookup by airport code, e.g. LGW → 40 minutes.
     */
    public Map<String, AirportSla> getSlasByAirportCode() {
        return slasByAirportCode;
    }

    public Optional<AirportSla> findByCode(String airportCode) {
        return Optional.ofNullable(slasByAirportCode.get(airportCode));
    }

    public boolean existsByCode(String airportCode) {
        return slasByAirportCode.containsKey(airportCode);
    }

    private void cacheSlas(List<AirportSla> airportSlas) {
        this.slas = List.copyOf(airportSlas);
        Map<String, AirportSla> byCode = new LinkedHashMap<>();
        for (AirportSla sla : this.slas) {
            byCode.put(sla.airportCode(), sla);
        }
        this.slasByAirportCode = Collections.unmodifiableMap(byCode);
    }
}
