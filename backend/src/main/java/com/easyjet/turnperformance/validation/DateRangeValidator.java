package com.easyjet.turnperformance.validation;

import com.easyjet.turnperformance.api.exception.InvalidDateRangeException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Validates inclusive from/to query parameters for performance endpoints.
 */
@Component
public class DateRangeValidator {

    public record DateRange(LocalDate from, LocalDate to) {
    }

    public DateRange validateInclusiveRange(String from, String to) {
        LocalDate fromDate = parseDate(from, "from");
        LocalDate toDate = parseDate(to, "to");
        if (fromDate.isAfter(toDate)) {
            throw new InvalidDateRangeException("'from' must be on or before 'to'");
        }
        return new DateRange(fromDate, toDate);
    }

    private LocalDate parseDate(String value, String paramName) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new InvalidDateRangeException(
                    "Query parameter '" + paramName + "' must be a date in YYYY-MM-DD format");
        }
    }
}
