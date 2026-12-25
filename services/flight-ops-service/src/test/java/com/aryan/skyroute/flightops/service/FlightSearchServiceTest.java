package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.exception.ServiceUnavailableException;
import com.aryan.skyroute.flightops.client.AirlineClient;
import com.aryan.skyroute.flightops.client.LocationClient;
import com.aryan.skyroute.flightops.client.PricingClient;
import com.aryan.skyroute.flightops.client.SeatClient;
import com.aryan.skyroute.flightops.dto.FlightSearchRequest;
import com.aryan.skyroute.flightops.model.Flight;
import com.aryan.skyroute.flightops.model.FlightInstance;
import com.aryan.skyroute.flightops.repository.FlightInstanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FlightSearchServiceTest {

    private static final LocalDate DATE = LocalDate.now().plusDays(30);

    private final FlightInstanceRepository instances = mock(FlightInstanceRepository.class);
    private final AirlineClient airlines = mock(AirlineClient.class);
    private final PricingClient pricing = mock(PricingClient.class);
    private final SeatClient seats = mock(SeatClient.class);
    private final FlightSearchService search = new FlightSearchService(instances, airlines, pricing,
            new FlightAssembler(airlines, mock(LocationClient.class), seats));

    @BeforeEach
    void threeFlightsAt8And12And16() {
        List<FlightInstance> found = List.of(departure(1L, 8), departure(2L, 12), departure(3L, 16));
        when(airlines.getActiveAirlineIds(any())).thenReturn(List.of(3L));
        when(instances.findAll(anySpec())).thenReturn(found);
        when(seats.countFree(any(), any())).thenReturn(Map.of(1L, 9L, 2L, 9L, 3L, 9L));
        when(pricing.getLowestFares(any(), any())).thenReturn(List.of(fare(1L, "9000"), fare(2L, "4500.50"),
                fare(3L, "6000")));
    }

    private static Specification<FlightInstance> anySpec() {
        return any();
    }

    private static FlightInstance departure(Long id, int hour) {
        Flight flight = new Flight();
        flight.setId(id);
        FlightInstance instance = new FlightInstance();
        instance.setId(id);
        instance.setFlight(flight);
        instance.setAirlineId(3L);
        instance.setAircraftId(7L);
        instance.setDepartureAirportId(1L);
        instance.setArrivalAirportId(2L);
        instance.setDepartureAt(DATE.atTime(hour, 0).toInstant(ZoneOffset.UTC));
        return instance;
    }

    private static FareResponse fare(Long flightId, String price) {
        return FareResponse.builder().flightId(flightId).totalPrice(new BigDecimal(price)).build();
    }

    private static FlightSearchRequest request(FlightSearchRequest.SortBy sortBy, String maxPrice, Integer page,
                                               Integer size, Set<Long> airlineIds) {
        return new FlightSearchRequest(1L, 2L, DATE, 2, CabinClassType.ECONOMY, airlineIds, null, null,
                maxPrice == null ? null : new BigDecimal(maxPrice), null, null, null, sortBy, null, page, size);
    }

    private List<Long> ids(FlightSearchRequest request) {
        return search.search(request).content().stream().map(FlightInstanceResponse::id).toList();
    }

    @Test
    void sortsByPriceAcrossAllPages() {
        assertThat(ids(request(FlightSearchRequest.SortBy.PRICE, null, 0, 2, null))).containsExactly(2L, 3L);
        assertThat(ids(request(FlightSearchRequest.SortBy.PRICE, null, 1, 2, null))).containsExactly(1L);
    }

    @Test
    void priceFilterCountsInTheTotal() {
        PageResponse<FlightInstanceResponse> result = search.search(request(null, "6000", 0, 1, null));
        assertThat(result.totalElements()).isEqualTo(2);
        assertThat(result.totalPages()).isEqualTo(2);
        assertThat(result.content().getFirst().lowestFare().totalPrice()).isEqualByComparingTo("4500.50");
    }

    @Test
    void allFaresAreFetchedInOneCall() {
        search.search(request(null, null, null, null, null));
        verify(pricing, times(1)).getLowestFares(Set.of(1L, 2L, 3L), CabinClassType.ECONOMY);
    }

    @Test
    void flightsWithoutAFareInTheCabinAreLeftOut() {
        when(pricing.getLowestFares(any(), any())).thenReturn(List.of(fare(3L, "1")));
        assertThat(ids(request(null, null, null, null, null))).containsExactly(3L);
    }

    @Test
    void fullFlightsAndFlightsWithoutTheCabinAreLeftOut() {
        // 2 passengers: flight 1 has one seat left, flight 3 has no economy seats at all
        when(seats.countFree(any(), any())).thenReturn(Map.of(1L, 1L, 2L, 2L));
        assertThat(ids(request(null, null, null, null, null))).containsExactly(2L);
    }

    @Test
    void withoutSeatServiceAllFlightsAreShown() {
        when(seats.countFree(any(), any())).thenThrow(new ServiceUnavailableException("down"));
        PageResponse<FlightInstanceResponse> result = search.search(request(null, null, null, null, null));
        assertThat(result.totalElements()).isEqualTo(3);
        assertThat(result.content().getFirst().availableSeats()).isNull();
    }

    @Test
    void withoutPricingServiceFlightsAreShownWithoutPrices() {
        when(pricing.getLowestFares(any(), any())).thenThrow(new ServiceUnavailableException("down"));
        assertThat(ids(request(FlightSearchRequest.SortBy.PRICE, null, null, null, null))).containsExactly(1L, 2L, 3L);
        assertThatThrownBy(() -> search.search(request(null, "6000", null, null, null)))
                .isInstanceOf(ServiceUnavailableException.class);
    }

    @Test
    void anAirlineThatMayNotSellFindsNothing() {
        assertThat(ids(request(null, null, null, null, Set.of(99L)))).isEmpty();
        verify(instances, never()).findAll(anySpec());
    }
}
