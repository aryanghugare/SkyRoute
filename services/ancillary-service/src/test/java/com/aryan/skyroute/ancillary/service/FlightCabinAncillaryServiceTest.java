package com.aryan.skyroute.ancillary.service;

import com.aryan.skyroute.ancillary.client.AirlineClient;
import com.aryan.skyroute.ancillary.client.FlightClient;
import com.aryan.skyroute.ancillary.client.SeatClient;
import com.aryan.skyroute.ancillary.dto.AncillaryRequest;
import com.aryan.skyroute.ancillary.dto.FlightCabinAncillaryRequest;
import com.aryan.skyroute.ancillary.dto.InsuranceCoverageRequest;
import com.aryan.skyroute.ancillary.model.Ancillary;
import com.aryan.skyroute.ancillary.model.InsuranceCoverage;
import com.aryan.skyroute.ancillary.repository.AncillaryRepository;
import com.aryan.skyroute.ancillary.repository.FlightCabinAncillaryRepository;
import com.aryan.skyroute.ancillary.repository.InsuranceCoverageRepository;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.CabinClassResponse;
import com.aryan.skyroute.common.dto.FlightCabinAncillaryResponse;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.common.enums.AncillaryType;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.CoverageType;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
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

class FlightCabinAncillaryServiceTest {

    private static final CurrentUser OWNER = new CurrentUser(10L, "o@example.com", UserRole.ROLE_AIRLINE_OWNER);

    private final FlightCabinAncillaryRepository repository = mock(FlightCabinAncillaryRepository.class);
    private final AncillaryRepository catalogue = mock(AncillaryRepository.class);
    private final InsuranceCoverageRepository coverageRepository = mock(InsuranceCoverageRepository.class);
    private final AirlineClient airlines = mock(AirlineClient.class);
    private final FlightClient flights = mock(FlightClient.class);
    private final SeatClient seats = mock(SeatClient.class);
    private final OwnAirline ownAirline = new OwnAirline(airlines, flights);
    private final AncillaryService ancillaries =
            new AncillaryService(catalogue, repository, coverageRepository, ownAirline);
    private final InsuranceCoverageService coverages =
            new InsuranceCoverageService(coverageRepository, ancillaries, ownAirline);
    private final FlightCabinAncillaryService service =
            new FlightCabinAncillaryService(repository, ancillaries, coverages, ownAirline, seats);
    private final Ancillary bag = extra(1L, AncillaryType.BAGGAGE);
    private final Ancillary insurance = extra(2L, AncillaryType.TRAVEL_PROTECTION);

    @BeforeEach
    void airline3FliesFlight5WithAircraft7() {
        when(airlines.getAirlineByOwner(10L)).thenReturn(AirlineResponse.builder().id(3L).build());
        when(flights.getFlight(5L)).thenReturn(FlightResponse.builder().id(5L).airlineId(3L).aircraftId(7L).build());
        when(seats.getCabinClass(1L)).thenReturn(
                CabinClassResponse.builder().id(1L).aircraftId(7L).type(CabinClassType.ECONOMY).build());
        when(seats.getCabinClass(2L)).thenReturn(
                CabinClassResponse.builder().id(2L).aircraftId(8L).type(CabinClassType.ECONOMY).build());
        when(catalogue.findById(1L)).thenReturn(Optional.of(bag));
        when(catalogue.findById(2L)).thenReturn(Optional.of(insurance));
    }

    private static Ancillary extra(Long id, AncillaryType type) {
        Ancillary extra = new Ancillary();
        extra.setId(id);
        extra.setAirlineId(3L);
        extra.setType(type);
        extra.setName("Extra " + id);
        return extra;
    }

    private static FlightCabinAncillaryRequest request(Long cabinId, Long extraId, boolean included) {
        return new FlightCabinAncillaryRequest(5L, cabinId, extraId, new BigDecimal("999.50"), null, included, null);
    }

    private static InsuranceCoverageRequest coverage(Long extraId) {
        return new InsuranceCoverageRequest(extraId, CoverageType.BAGGAGE_LOSS, "Lost bags", null,
                new BigDecimal("20000"), null, null, 0, null);
    }

    @Test
    void anExtraIncludedInTheFareCostsNothing() {
        assertThat(service.create(OWNER, request(1L, 1L, false)).price()).isEqualByComparingTo("999.50");
        assertThat(service.create(OWNER, request(1L, 1L, true)).price()).isZero();
    }

    @Test
    void cabinMustBeOnTheAircraftOfTheFlight() {
        assertThatThrownBy(() -> service.create(OWNER, request(2L, 1L, false)))
                .isInstanceOf(BadRequestException.class);
        verify(repository, never()).saveAll(any());
    }

    @Test
    void onlyInsuranceComesWithItsActiveCoverages() {
        InsuranceCoverage active = new InsuranceCoverage();
        active.setAncillary(insurance);
        active.setCoverageType(CoverageType.BAGGAGE_LOSS);
        active.setActive(true);
        InsuranceCoverage inactive = new InsuranceCoverage();
        inactive.setAncillary(insurance);
        when(coverageRepository.findByAncillaryIdInOrderByDisplayOrderAscNameAsc(Set.of(2L)))
                .thenReturn(List.of(active, inactive));

        List<FlightCabinAncillaryResponse> created =
                service.createAll(OWNER, List.of(request(1L, 1L, false), request(1L, 2L, false)));

        assertThat(created).extracting(e -> e.coverages().size()).containsExactly(0, 1);
    }

    @Test
    void coverageBelongsToInsuranceOnly() {
        assertThat(coverages.create(OWNER, coverage(2L)).active()).isTrue();
        assertThatThrownBy(() -> coverages.create(OWNER, coverage(1L))).isInstanceOf(BadRequestException.class);
    }

    @Test
    void anExtraThatFlightsOfferCannotBeDeleted() {
        when(repository.existsByAncillaryId(1L)).thenReturn(true);

        assertThatThrownBy(() -> ancillaries.delete(OWNER, 1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void anInsuranceWithCoveragesStaysAnInsurance() {
        when(coverageRepository.existsByAncillaryId(2L)).thenReturn(true);

        assertThatThrownBy(() -> ancillaries.update(OWNER, 2L,
                new AncillaryRequest(AncillaryType.BAGGAGE, "Bag", null, null, 0)))
                .isInstanceOf(ConflictException.class);
    }
}
