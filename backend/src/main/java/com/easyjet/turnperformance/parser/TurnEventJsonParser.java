package com.easyjet.turnperformance.parser;

import com.easyjet.turnperformance.domain.TurnEvent;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.util.List;

/**
 * Deserializes turn-events.json into domain events.
 */
public class TurnEventJsonParser {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    public List<TurnEvent> parse(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<TurnEvent>>() {});
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to parse turn events JSON", ex);
        }
    }
}
