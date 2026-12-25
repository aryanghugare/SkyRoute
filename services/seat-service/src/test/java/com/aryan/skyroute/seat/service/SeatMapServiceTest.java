package com.aryan.skyroute.seat.service;

import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.seat.client.AirlineClient;
import com.aryan.skyroute.seat.dto.CabinClassRequest;
import com.aryan.skyroute.seat.dto.SeatMapRequest;
import com.aryan.skyroute.seat.dto.SeatMapResponse;
import com.aryan.skyroute.seat.model.CabinClass;
import com.aryan.skyroute.seat.model.Seat;
import com.aryan.skyroute.seat.model.SeatMap;
import com.aryan.skyroute.seat.repository.CabinClassRepository;
import com.aryan.skyroute.seat.repository.SeatMapRepository;
import com.aryan.skyroute.seat.repository.SeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SeatMapServiceTest {

    private static final CurrentUser OWNER = new CurrentUser(10L, "o@example.com", UserRole.ROLE_AIRLINE_OWNER);

    private final CabinClassRepository cabinRepository = mock(CabinClassRepository.class);
    private final SeatMapRepository seatMapRepository = mock(SeatMapRepository.class);
    private final AirlineClient airlines = mock(AirlineClient.class);
    private final TransactionTemplate transaction = new TransactionTemplate(mock(PlatformTransactionManager.class));
    private final CabinClassService cabins =
            new CabinClassService(cabinRepository, seatMapRepository, airlines, transaction);
    private final SeatMapService seatMaps =
            new SeatMapService(seatMapRepository, mock(SeatRepository.class), cabins, transaction);

    @BeforeEach
    void anAircraftWith60EconomyAnd8BusinessSeats() {
        when(airlines.getAirlineByOwner(10L)).thenReturn(AirlineResponse.builder().id(3L).build());
        when(airlines.getAircraft(7L)).thenReturn(AircraftResponse.builder().id(7L).airlineId(3L).code("VT-SKA")
                .economySeats(60).premiumEconomySeats(0).businessSeats(8).firstClassSeats(0).build());
        CabinClass economy = cabin(1L, CabinClassType.ECONOMY);
        when(cabinRepository.findById(1L)).thenReturn(Optional.of(economy));
        when(seatMapRepository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    private static CabinClass cabin(Long id, CabinClassType type) {
        CabinClass cabin = new CabinClass();
        cabin.setId(id);
        cabin.setAirlineId(3L);
        cabin.setAircraftId(7L);
        cabin.setType(type);
        return cabin;
    }

    private static SeatMapRequest map(String layout, int firstRow, int rows, Set<Integer> legroom) {
        return new SeatMapRequest(1L, "Standard", layout, firstRow, rows, legroom,
                new BigDecimal("300"), new BigDecimal("200.50"), new BigDecimal("500"));
    }

    @ParameterizedTest
    @CsvSource({"3-3, WMAAMW", "2-2, WAAW", "1-2-1, WAAW", "3-4-3, WMAAMMAAMW", "1-1, WW"})
    void layoutDecidesWindowMiddleAndAisle(String layout, String expected) {
        List<Seat> row = new SeatLayout(layout).generate(oneRow(), map(layout, 1, 1, null));
        assertThat(row.stream().map(s -> s.getType().name().substring(0, 1)).collect(Collectors.joining()))
                .isEqualTo(expected);
    }

    private static SeatMap oneRow() {
        SeatMap map = new SeatMap();
        map.setFirstRow(1);
        map.setTotalRows(1);
        return map;
    }

    @Test
    void seatsGetNumbersAndSurcharges() {
        SeatMapResponse created = seatMaps.create(OWNER, map("3-3", 5, 10, Set.of(5)));
        assertThat(created.seats()).hasSize(60);
        assertThat(created.seats().getFirst().seatNumber()).isEqualTo("5A");
        assertThat(created.seats().getLast().seatNumber()).isEqualTo("14F");
        assertThat(created.seats().get(0).surcharge()).isEqualByComparingTo("800");
        assertThat(created.seats().get(1).surcharge()).isEqualByComparingTo("500");
        assertThat(created.seats().get(8).surcharge()).isEqualByComparingTo("200.50");
    }

    @Test
    void theLetterIIsSkipped() {
        List<Seat> row = new SeatLayout("3-4-3").generate(oneRow(), map("3-4-3", 1, 1, null));
        assertThat(row.get(7).getSeatNumber()).isEqualTo("1H");
        assertThat(row.get(8).getSeatNumber()).isEqualTo("1J");
    }

    @Test
    void moreSeatsThanTheAircraftHasAreRejected() {
        assertThatThrownBy(() -> seatMaps.create(OWNER, map("3-3", 1, 11, null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("only 60");
    }

    @Test
    void twoCabinsCannotShareARow() {
        SeatMap business = new SeatMap();
        business.setCabinClass(cabin(2L, CabinClassType.BUSINESS));
        business.setFirstRow(1);
        business.setTotalRows(2);
        when(seatMapRepository.findByCabinClassAircraftId(7L)).thenReturn(List.of(business));

        assertThatThrownBy(() -> seatMaps.create(OWNER, map("3-3", 2, 5, null)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("BUSINESS");
        assertThat(seatMaps.create(OWNER, map("3-3", 3, 5, null)).seats()).hasSize(30);
    }

    @Test
    void aCabinTheAircraftDoesNotHaveIsRejected() {
        CabinClassRequest first = new CabinClassRequest(7L, CabinClassType.FIRST, null, null, null);
        assertThatThrownBy(() -> cabins.create(OWNER, first)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void anotherAirlinesCabinLooksLikeItDoesNotExist() {
        when(airlines.getAirlineByOwner(10L)).thenReturn(AirlineResponse.builder().id(99L).build());
        assertThatThrownBy(() -> seatMaps.create(OWNER, map("3-3", 1, 1, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
