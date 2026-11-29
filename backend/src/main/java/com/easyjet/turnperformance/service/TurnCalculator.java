package com.easyjet.turnperformance.service;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Pure turn timing and SLA calculations.
 */
@Component
public class TurnCalculator {

    public long minutesBetween(LocalDateTime start, LocalDateTime end) {
        return ChronoUnit.MINUTES.between(start, end);
    }

    public boolean metSla(long totalTurnMinutes, int slaTargetMinutes) {
        return totalTurnMinutes <= slaTargetMinutes;
    }
}
