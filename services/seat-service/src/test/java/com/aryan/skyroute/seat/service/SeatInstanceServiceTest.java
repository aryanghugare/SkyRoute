package com.aryan.skyroute.seat.service;

import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.SeatAvailabilityStatus;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.seat.model.CabinClass;
import com.aryan.skyroute.seat.model.Seat;
import com.aryan.skyroute.seat.model.SeatInstance;
import com.aryan.skyroute.seat.model.SeatMap;
import com.aryan.skyroute.seat.repository.SeatInstanceRepository;
import com.aryan.skyroute.seat.repository.SeatMapRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SeatInstanceServiceTest {

    private final SeatInstanceRepository seatInstances = mock(SeatInstanceRepository.class);
    private final SeatMapRepository seatMaps = mock(SeatMapRepository.class);
    private final SeatInstanceService service = new SeatInstanceService(seatInstances, seatMaps);

    private static SeatMap map(CabinClassType type, String... numbers) {
        CabinClass cabin = new CabinClass();
        cabin.setAirlineId(3L);
        cabin.setType(type);
        SeatMap map = new SeatMap();
        map.setCabinClass(cabin);
        for (String number : numbers) {
            Seat seat = new Seat();
            seat.setSeatNumber(number);
            seat.setSurcharge(new BigDecimal("300"));
            seat.setBlocked(number.equals("3C"));
            map.getSeats().add(seat);
        }
        return map;
    }

    @SuppressWarnings("unchecked")
    private List<SeatInstance> created() {
        ArgumentCaptor<List<SeatInstance>> saved = ArgumentCaptor.forClass(List.class);
        verify(seatInstances).saveAllAndFlush(saved.capture());
        return saved.getValue();
    }

    @Test
    void aDepartureGetsACopyOfEverySeat() {
        SeatMap business = map(CabinClassType.BUSINESS, "1A");
        SeatMap economy = map(CabinClassType.ECONOMY, "3A", "3B", "3C");
        when(seatMaps.findByCabinClassAircraftId(7L)).thenReturn(List.of(business, economy));

        assertThat(service.createSeats(100L, 7L)).isEqualTo(4);
        assertThat(created()).extracting(SeatInstance::getSeatNumber).containsExactly("1A", "3A", "3B", "3C");
        assertThat(created()).extracting(SeatInstance::getStatus).containsExactly(
                SeatAvailabilityStatus.AVAILABLE, SeatAvailabilityStatus.AVAILABLE,
                SeatAvailabilityStatus.AVAILABLE, SeatAvailabilityStatus.BLOCKED);
        assertThat(created().getFirst().getSurcharge()).isEqualByComparingTo("300");
    }

    @Test
    void aSoldSeatIsBookedEvenIfItWasBlockedMeanwhile() {
        SeatInstance free = new SeatInstance();
        free.setStatus(SeatAvailabilityStatus.AVAILABLE);
        SeatInstance blocked = new SeatInstance();
        blocked.setStatus(SeatAvailabilityStatus.BLOCKED);
        when(seatInstances.findAllById(List.of(1L, 2L))).thenReturn(List.of(free, blocked));

        service.markBooked("K7QX2M", List.of(1L, 2L));

        assertThat(List.of(free, blocked)).extracting(SeatInstance::getStatus)
                .containsOnly(SeatAvailabilityStatus.BOOKED);
    }

    @Test
    void theSameEventTwiceCreatesSeatsOnce() {
        SeatMap economy = map(CabinClassType.ECONOMY, "3A");
        when(seatMaps.findByCabinClassAircraftId(7L)).thenReturn(List.of(economy));
        when(seatInstances.existsByFlightInstanceIdAndCabinClass(100L, CabinClassType.ECONOMY)).thenReturn(true);
        assertThat(service.createSeats(100L, 7L)).isZero();
    }

    @ParameterizedTest
    @CsvSource({"AVAILABLE, true", "BLOCKED, true", "HELD, false", "BOOKED, false"})
    void anAirlineCannotBlockATravelersSeat(SeatAvailabilityStatus status, boolean allowed) {
        SeatInstance seat = new SeatInstance();
        seat.setAirlineId(3L);
        seat.setSeatNumber("3A");
        seat.setStatus(status);
        when(seatInstances.findById(5L)).thenReturn(Optional.of(seat));
        when(seatInstances.saveAndFlush(seat)).thenReturn(seat);

        if (allowed) {
            assertThat(service.setBlocked(3L, 5L, true).status()).isEqualTo(SeatAvailabilityStatus.BLOCKED);
        } else {
            assertThatThrownBy(() -> service.setBlocked(3L, 5L, true)).isInstanceOf(ConflictException.class);
            assertThat(seat.getStatus()).isEqualTo(status);
        }
    }
}
