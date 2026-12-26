package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.client.AirlineClient;
import com.aryan.skyroute.booking.config.BookingSettings;
import com.aryan.skyroute.booking.dto.BookingStatistics;
import com.aryan.skyroute.booking.repository.BookingRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StatisticsServiceTest {

    private final BookingRepository repository = mock(BookingRepository.class);
    private final StatisticsService service = new StatisticsService(repository, mock(AirlineClient.class),
            new BookingSettings(Duration.ofMinutes(15), ZoneId.of("Asia/Kolkata")));

    private record Row(LocalDate getDay, long getBookings, long getPassengers, BigDecimal getRevenue)
            implements BookingRepository.DailySales {
    }

    @Test
    void addsUpDaysAndMonthsAndFillsTheGaps() {
        when(repository.findDailySales(any(), any(), any())).thenReturn(List.of(
                new Row(LocalDate.of(2026, 12, 27), 2, 3, new BigDecimal("100.10")),
                new Row(LocalDate.of(2026, 12, 1), 1, 1, new BigDecimal("50.20")),
                new Row(LocalDate.of(2026, 1, 5), 1, 2, new BigDecimal("10"))));

        BookingStatistics statistics = service.calculate(3L, LocalDate.of(2026, 12, 27));

        assertThat(statistics.today().bookings()).isEqualTo(2);
        assertThat(statistics.thisMonth().revenue()).isEqualByComparingTo("150.30");
        assertThat(statistics.last30Days()).hasSize(30);
        assertThat(statistics.last30Days().getFirst().date()).isEqualTo(LocalDate.of(2026, 11, 28));
        assertThat(statistics.last12Months()).hasSize(12);
        assertThat(statistics.last12Months().getFirst().month()).isEqualTo(YearMonth.of(2026, 1));
        assertThat(statistics.last12Months().getFirst().sales().passengers()).isEqualTo(2);
        assertThat(statistics.last12Months().get(1).sales().revenue()).isZero();
    }
}
