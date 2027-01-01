package com.aryan.skyroute.seat.service;

import com.aryan.skyroute.common.dto.SeatHoldRequest;
import com.aryan.skyroute.common.dto.SeatInstanceResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.SeatAvailabilityStatus;
import com.aryan.skyroute.common.exception.BadRequestException;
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
import org.springframework.dao.QueryTimeoutException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SeatInstanceServiceTest {

    private final SeatInstanceRepository seatInstances = mock(SeatInstanceRepository.class);
    private final SeatMapRepository seatMaps = mock(SeatMapRepository.class);
    private final SeatHolds holds = mock(SeatHolds.class);
    private final SeatInstanceService service = new SeatInstanceService(seatInstances, seatMaps, holds);

    private static SeatInstance seat(Long id, String number, SeatAvailabilityStatus status) {
        SeatInstance seat = new SeatInstance();
        seat.setId(id);
        seat.setFlightInstanceId(100L);
        seat.setSeatNumber(number);
        seat.setCabinClass(CabinClassType.ECONOMY);
        seat.setStatus(status);
        return seat;
    }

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
        assertThat(free.getBookedBy()).isEqualTo("K7QX2M");
        // Sold seats need no hold any more.
        verify(holds).clear(List.of(1L, 2L));
    }

    @Test
    void aSeatThatAnotherBookingHasIsNotHandedOver() {
        SeatInstance sold = seat(1L, "3A", SeatAvailabilityStatus.BOOKED);
        sold.setBookedBy("K7QX2M");
        when(seatInstances.findAllById(List.of(1L))).thenReturn(List.of(sold));

        service.markBooked("ZZ9PLM", List.of(1L));
        // The same event again changes nothing either.
        service.markBooked("K7QX2M", List.of(1L));

        assertThat(sold.getBookedBy()).isEqualTo("K7QX2M");
    }

    @Test
    void aFreeSeatSomeoneIsPayingForShowsAsHeld() {
        List<SeatInstance> seats = List.of(seat(1L, "3A", SeatAvailabilityStatus.AVAILABLE),
                seat(2L, "3B", SeatAvailabilityStatus.AVAILABLE), seat(3L, "3C", SeatAvailabilityStatus.BOOKED));
        when(seatInstances.findByFlightInstanceIdOrderByRowNumberAscColumnLetterAsc(100L)).thenReturn(seats);
        // Only free seats are looked up: a booked seat has no hold.
        when(holds.held(List.of(1L, 2L))).thenReturn(Set.of(2L));

        assertThat(service.list(100L, null)).extracting(SeatInstanceResponse::status).containsExactly(
                SeatAvailabilityStatus.AVAILABLE, SeatAvailabilityStatus.HELD, SeatAvailabilityStatus.BOOKED);
        assertThat(service.cabins(100L).getFirst().availableSeats()).isEqualTo(1);
    }

    @Test
    void seatsAreHeldInOneOrderForTheTimeToPay() {
        when(seatInstances.findAllById(Set.of(1L, 2L))).thenReturn(List.of(
                seat(2L, "3B", SeatAvailabilityStatus.AVAILABLE), seat(1L, "3A", SeatAvailabilityStatus.AVAILABLE)));
        when(holds.hold(any(), any(), any())).thenReturn(null);

        assertThat(service.hold(new SeatHoldRequest("K7QX2M", 100L, Set.of(1L, 2L), 900))).isTrue();

        verify(holds).hold("K7QX2M", List.of(1L, 2L), Duration.ofMinutes(15));
    }

    @Test
    void withoutRedisNothingIsHeldAndTheCallerIsTold() {
        when(seatInstances.findAllById(Set.of(1L)))
                .thenReturn(List.of(seat(1L, "3A", SeatAvailabilityStatus.AVAILABLE)));
        when(holds.hold(any(), any(), any())).thenThrow(new QueryTimeoutException("Redis is down"));

        assertThat(service.hold(new SeatHoldRequest("K7QX2M", 100L, Set.of(1L), 900))).isFalse();
    }

    @Test
    void aSeatSomeoneElseHoldsIsNamed() {
        when(seatInstances.findAllById(Set.of(1L, 2L))).thenReturn(List.of(
                seat(1L, "3A", SeatAvailabilityStatus.AVAILABLE), seat(2L, "3B", SeatAvailabilityStatus.AVAILABLE)));
        when(holds.hold("K7QX2M", List.of(1L, 2L), Duration.ofMinutes(15))).thenReturn(2L);

        assertThatThrownBy(() -> service.hold(new SeatHoldRequest("K7QX2M", 100L, Set.of(1L, 2L), 900)))
                .isInstanceOf(ConflictException.class).hasMessage("Someone else is booking seat 3B");
    }

    @Test
    void onlyFreeSeatsOfTheDepartureCanBeHeld() {
        when(seatInstances.findAllById(Set.of(1L))).thenReturn(List.of(seat(1L, "3A", SeatAvailabilityStatus.BOOKED)));
        assertThatThrownBy(() -> service.hold(new SeatHoldRequest("K7QX2M", 100L, Set.of(1L), 900)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("3A");

        // A seat of another departure, and a seat that does not exist.
        assertThatThrownBy(() -> service.hold(new SeatHoldRequest("K7QX2M", 101L, Set.of(1L), 900)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.hold(new SeatHoldRequest("K7QX2M", 100L, Set.of(9L), 900)))
                .isInstanceOf(BadRequestException.class);
        verify(holds, never()).hold(any(), any(), any());
    }

    @Test
    void theSameEventTwiceCreatesSeatsOnce() {
        SeatMap economy = map(CabinClassType.ECONOMY, "3A");
        when(seatMaps.findByCabinClassAircraftId(7L)).thenReturn(List.of(economy));
        when(seatInstances.existsByFlightInstanceIdAndCabinClass(100L, CabinClassType.ECONOMY)).thenReturn(true);
        assertThat(service.createSeats(100L, 7L)).isZero();
    }

    @ParameterizedTest
    @CsvSource({"AVAILABLE, false, true", "BLOCKED, false, true", "AVAILABLE, true, false", "BOOKED, false, false"})
    void anAirlineCannotBlockATravelersSeat(SeatAvailabilityStatus status, boolean held, boolean allowed) {
        SeatInstance seat = new SeatInstance();
        seat.setAirlineId(3L);
        seat.setSeatNumber("3A");
        seat.setStatus(status);
        when(seatInstances.findById(5L)).thenReturn(Optional.of(seat));
        when(holds.held(List.of(5L))).thenReturn(held ? Set.of(5L) : Set.of());
        when(seatInstances.saveAndFlush(seat)).thenReturn(seat);

        if (allowed) {
            assertThat(service.setBlocked(3L, 5L, true).status()).isEqualTo(SeatAvailabilityStatus.BLOCKED);
        } else {
            assertThatThrownBy(() -> service.setBlocked(3L, 5L, true)).isInstanceOf(ConflictException.class);
            assertThat(seat.getStatus()).isEqualTo(status);
        }
    }
}
