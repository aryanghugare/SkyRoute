package com.aryan.skyroute.booking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Sold bookings of an airline. Every day and month is listed, also those without sales. */
public record BookingStatistics(Sales today, Sales thisMonth, List<Day> last30Days, List<Month> last12Months) {

    public record Sales(long bookings, long passengers, BigDecimal revenue) {

        public static final Sales NONE = new Sales(0, 0, BigDecimal.ZERO);

        public Sales plus(Sales other) {
            return new Sales(bookings + other.bookings, passengers + other.passengers, revenue.add(other.revenue));
        }
    }

    public record Day(LocalDate date, Sales sales) {
    }

    /** month is e.g. 2026-12. */
    public record Month(YearMonth month, Sales sales) {
    }
}
