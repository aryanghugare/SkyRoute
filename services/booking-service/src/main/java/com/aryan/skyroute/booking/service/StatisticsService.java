package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.client.AirlineClient;
import com.aryan.skyroute.booking.config.BookingSettings;
import com.aryan.skyroute.booking.dto.BookingStatistics;
import com.aryan.skyroute.booking.dto.BookingStatistics.Sales;
import com.aryan.skyroute.booking.repository.BookingRepository;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private static final int DAYS = 30;
    private static final int MONTHS = 12;

    private final BookingRepository bookings;
    private final AirlineClient airlines;
    private final BookingSettings settings;

    public BookingStatistics ofAirline(CurrentUser user) {
        return calculate(airlines.getAirlineByOwner(user.id()).id(), LocalDate.now(settings.reportingZone()));
    }

    /** One query for the whole year; days and months are added up from it. */
    BookingStatistics calculate(Long airlineId, LocalDate today) {
        YearMonth thisMonth = YearMonth.from(today);
        YearMonth firstMonth = thisMonth.minusMonths(MONTHS - 1);
        Map<LocalDate, Sales> byDay = bookings.findDailySales(airlineId,
                        firstMonth.atDay(1).atStartOfDay(settings.reportingZone()).toInstant(),
                        settings.reportingZone().getId()).stream()
                .collect(Collectors.toMap(BookingRepository.DailySales::getDay,
                        d -> new Sales(d.getBookings(), d.getPassengers(), d.getRevenue())));
        Map<YearMonth, Sales> byMonth = byDay.entrySet().stream()
                .collect(Collectors.toMap(e -> YearMonth.from(e.getKey()), Map.Entry::getValue, Sales::plus));

        List<BookingStatistics.Day> days = today.minusDays(DAYS - 1).datesUntil(today.plusDays(1))
                .map(day -> new BookingStatistics.Day(day, byDay.getOrDefault(day, Sales.NONE))).toList();
        List<BookingStatistics.Month> months = IntStream.range(0, MONTHS).mapToObj(firstMonth::plusMonths)
                .map(month -> new BookingStatistics.Month(month, byMonth.getOrDefault(month, Sales.NONE))).toList();
        return new BookingStatistics(byDay.getOrDefault(today, Sales.NONE),
                byMonth.getOrDefault(thisMonth, Sales.NONE), days, months);
    }
}
