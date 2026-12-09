package com.moneymate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.moneymate.recurring.service.RecurrenceSchedule;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class RecurrenceScheduleTest {

    @Test
    void monthlyOnThe31stFallsOnLastDayOfShortMonthsAndComesBack() {
        LocalDate feb = RecurrenceSchedule.next(LocalDate.of(2027, 1, 31), "MONTHLY", 1, 31);
        assertEquals(LocalDate.of(2027, 2, 28), feb);
        LocalDate mar = RecurrenceSchedule.next(feb, "MONTHLY", 1, 31);
        assertEquals(LocalDate.of(2027, 3, 31), mar);
    }

    @Test
    void leapYearFebruary() {
        assertEquals(LocalDate.of(2028, 2, 29), RecurrenceSchedule.next(LocalDate.of(2028, 1, 31), "MONTHLY", 1, 31));
    }

    @Test
    void everyTwoMonthsAndYearly() {
        assertEquals(LocalDate.of(2027, 3, 15), RecurrenceSchedule.next(LocalDate.of(2027, 1, 15), "MONTHLY", 2, 15));
        assertEquals(LocalDate.of(2028, 2, 29), RecurrenceSchedule.next(LocalDate.of(2027, 2, 28), "YEARLY", 1, 29));
    }

    @Test
    void dailyAndWeekly() {
        assertEquals(LocalDate.of(2027, 1, 4), RecurrenceSchedule.next(LocalDate.of(2027, 1, 1), "DAILY", 3, 1));
        assertEquals(LocalDate.of(2027, 1, 15), RecurrenceSchedule.next(LocalDate.of(2027, 1, 1), "WEEKLY", 2, 1));
    }

    @Test
    void pastStartDatesAreSkippedNotBackFilled() {
        LocalDate today = LocalDate.of(2027, 3, 10);
        assertEquals(LocalDate.of(2027, 3, 31),
                RecurrenceSchedule.firstOnOrAfter(LocalDate.of(2027, 1, 31), "MONTHLY", 1, 31, today));
        assertEquals(today, RecurrenceSchedule.firstOnOrAfter(today, "MONTHLY", 1, 10, today));
        assertEquals(LocalDate.of(2027, 5, 1), RecurrenceSchedule.firstOnOrAfter(LocalDate.of(2027, 5, 1), "DAILY", 1, 1, today));
    }
}
