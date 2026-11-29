package com.easyjet.turnperformance.validation;

import com.easyjet.turnperformance.api.exception.InvalidDateRangeException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DateRangeValidatorTest {

    private final DateRangeValidator validator = new DateRangeValidator();

    @Test
    void validateInclusiveRangeParsesValidDates() {
        DateRangeValidator.DateRange range = validator.validateInclusiveRange("2026-08-03", "2026-08-09");

        assertEquals(LocalDate.parse("2026-08-03"), range.from());
        assertEquals(LocalDate.parse("2026-08-09"), range.to());
    }

    @Test
    void validateInclusiveRangeAllowsSameFromAndTo() {
        DateRangeValidator.DateRange range = validator.validateInclusiveRange("2026-08-03", "2026-08-03");

        assertEquals(LocalDate.parse("2026-08-03"), range.from());
        assertEquals(LocalDate.parse("2026-08-03"), range.to());
    }

    @Test
    void validateInclusiveRangeRejectsInvalidFromDate() {
        assertThrows(InvalidDateRangeException.class,
                () -> validator.validateInclusiveRange("03-08-2026", "2026-08-09"));
    }

    @Test
    void validateInclusiveRangeRejectsInvalidToDate() {
        assertThrows(InvalidDateRangeException.class,
                () -> validator.validateInclusiveRange("2026-08-03", "not-a-date"));
    }

    @Test
    void validateInclusiveRangeRejectsFromAfterTo() {
        assertThrows(InvalidDateRangeException.class,
                () -> validator.validateInclusiveRange("2026-08-09", "2026-08-03"));
    }
}
