package com.moneymate.recurring.service;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Pure date maths for recurring rules. Monthly and yearly rules keep an "anchor day" (for example the 31st), so a
 * rule that fell back to the 28th in February returns to the 31st in March. Days that do not exist in a month fall on
 * its last day.
 */
public final class RecurrenceSchedule {

    public static final String DAILY = "DAILY";
    public static final String WEEKLY = "WEEKLY";
    public static final String MONTHLY = "MONTHLY";
    public static final String YEARLY = "YEARLY";

    private RecurrenceSchedule() {
    }

    /** The occurrence after `current`. */
    public static LocalDate next(LocalDate current, String frequency, int interval, int anchorDay) {
        return switch (frequency) {
            case DAILY -> current.plusDays(interval);
            case WEEKLY -> current.plusWeeks(interval);
            case MONTHLY -> onDay(YearMonth.from(current).plusMonths(interval), anchorDay);
            case YEARLY -> onDay(YearMonth.from(current).plusYears(interval), anchorDay);
            default -> throw new IllegalArgumentException("Unknown frequency " + frequency);
        };
    }

    /** The first occurrence on or after `from`, counting from the rule's start date. Past dates are not back-filled. */
    public static LocalDate firstOnOrAfter(LocalDate start, String frequency, int interval, int anchorDay, LocalDate from) {
        LocalDate date = start;
        while (date.isBefore(from)) {
            date = next(date, frequency, interval, anchorDay);
        }
        return date;
    }

    private static LocalDate onDay(YearMonth month, int anchorDay) {
        return month.atDay(Math.min(anchorDay, month.lengthOfMonth()));
    }
}
