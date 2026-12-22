package com.aryan.skyroute.location.service;

import com.aryan.skyroute.common.dto.AirportResponse;
import com.aryan.skyroute.common.dto.CityResponse;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.location.dto.AirportRequest;
import com.aryan.skyroute.location.dto.BulkResult;
import com.aryan.skyroute.location.dto.CityRequest;
import com.aryan.skyroute.location.model.Airport;
import com.aryan.skyroute.location.model.City;
import com.aryan.skyroute.location.repository.AirportRepository;
import com.aryan.skyroute.location.repository.CityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LocationServicesTest {

    @Mock
    private CityRepository cities;
    @Mock
    private AirportRepository airports;
    @InjectMocks
    private CityService cityService;
    @InjectMocks
    private AirportService airportService;

    private final City delhi = new City();

    @BeforeEach
    void setUp() {
        delhi.setId(1L);
        delhi.setName("Delhi");
        delhi.setCityCode("DEL");
        when(cities.findById(1L)).thenReturn(Optional.of(delhi));
        when(cities.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        when(airports.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    private static CityRequest city(String code) {
        return new CityRequest(" Mumbai ", code, "in", "India", null);
    }

    private static AirportRequest airport(String code, String zone, Long cityId) {
        return new AirportRequest(code, "Indira Gandhi International", zone, cityId, null, null, 28.55, 77.1);
    }

    @Test
    void codesAreStoredInUpperCase() {
        CityResponse created = cityService.create(city("bom"));
        assertThat(created.cityCode()).isEqualTo("BOM");
        assertThat(created.countryCode()).isEqualTo("IN");
        assertThat(created.name()).isEqualTo("Mumbai");
    }

    @Test
    void duplicateCityCodeIsAConflictEvenWhenTwoRequestsRace() {
        when(cities.existsByCityCode("BOM")).thenReturn(true, false);
        when(cities.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("unique"));
        assertThatThrownBy(() -> cityService.create(city("BOM"))).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> cityService.create(city("BOM"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void cityWithAirportsCannotBeDeleted() {
        when(airports.existsByCityId(1L)).thenReturn(true);
        assertThatThrownBy(() -> cityService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(cities, never()).delete(any());
    }

    @Test
    void bulkImportAddsTheGoodRowsAndExplainsTheOthers() {
        when(airports.existsByIataCode("BOM")).thenReturn(true);
        BulkResult<AirportResponse> result = airportService.createAll(List.of(
                airport("del", "Asia/Kolkata", 1L),
                airport("BOM", "Asia/Kolkata", 1L),
                airport("XXA", "Asia/Kolkata", 99L),
                airport("XXB", "Mars/Base", 1L)));

        assertThat(result.created()).extracting(AirportResponse::iataCode).containsExactly("DEL");
        assertThat(result.skipped()).extracting(BulkResult.Skipped::code).containsExactly("BOM", "XXA", "XXB");
        assertThat(result.skipped()).extracting(BulkResult.Skipped::reason).containsExactly(
                "Airport BOM already exists",
                "City not found with id 99",
                "Unknown time zone Mars/Base; use e.g. Asia/Kolkata");
    }

    @Test
    void aRejectedUpdateLeavesTheAirportUnchanged() {
        Airport existing = new Airport();
        existing.setId(5L);
        existing.setIataCode("DEL");
        existing.setCity(delhi);
        when(airports.findById(5L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> airportService.update(5L, airport("NEW", "+05:30", 1L)))
                .isInstanceOf(BadRequestException.class);
        assertThat(existing.getIataCode()).isEqualTo("DEL");
    }
}
