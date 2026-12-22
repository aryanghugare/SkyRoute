package com.aryan.skyroute.location.service;

import com.aryan.skyroute.common.dto.AirportResponse;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.exception.SkyRouteException;
import com.aryan.skyroute.location.config.CacheConfig;
import com.aryan.skyroute.location.dto.AirportRequest;
import com.aryan.skyroute.location.dto.BulkResult;
import com.aryan.skyroute.location.model.Airport;
import com.aryan.skyroute.location.model.City;
import com.aryan.skyroute.location.repository.AirportRepository;
import com.aryan.skyroute.location.repository.CityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AirportService {

    private final AirportRepository airports;
    private final CityRepository cities;

    @Cacheable(CacheConfig.AIRPORT)
    public AirportResponse get(Long id) {
        return toResponse(find(id));
    }

    @Cacheable(cacheNames = CacheConfig.AIRPORT_LIST, key = "'all'")
    public List<AirportResponse> list() {
        return airports.findAll(Sort.by("name")).stream().map(AirportService::toResponse).toList();
    }

    public List<AirportResponse> listByCity(Long cityId) {
        return airports.findByCityIdOrderByName(cityId).stream().map(AirportService::toResponse).toList();
    }

    /** Unknown ids are left out. */
    public List<AirportResponse> getAll(Collection<Long> ids) {
        return airports.findByIdIn(ids).stream().map(AirportService::toResponse).toList();
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.AIRPORT_LIST, allEntries = true)
    public AirportResponse create(AirportRequest request) {
        return toResponse(save(newAirport(request)));
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.AIRPORT_LIST, allEntries = true)
    public BulkResult<AirportResponse> createAll(List<AirportRequest> requests) {
        List<AirportResponse> created = new ArrayList<>();
        List<BulkResult.Skipped> skipped = new ArrayList<>();
        for (AirportRequest request : requests) {
            Airport airport;
            try {
                airport = newAirport(request);
            } catch (SkyRouteException e) {
                skipped.add(new BulkResult.Skipped(request.iataCode(), e.getMessage()));
                continue;
            }
            created.add(toResponse(save(airport)));
        }
        return new BulkResult<>(created, skipped);
    }

    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.AIRPORT, CacheConfig.AIRPORT_LIST}, allEntries = true)
    public AirportResponse update(Long id, AirportRequest request) {
        Airport airport = find(id);
        if (airports.existsByIataCodeAndIdNot(request.iataCode(), id)) {
            throw duplicate(request.iataCode());
        }
        return toResponse(save(apply(airport, request)));
    }

    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.AIRPORT, CacheConfig.AIRPORT_LIST}, allEntries = true)
    public void delete(Long id) {
        airports.delete(find(id));
    }

    private Airport find(Long id) {
        return airports.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Airport not found with id " + id));
    }

    private Airport newAirport(AirportRequest request) {
        if (airports.existsByIataCode(request.iataCode())) {
            throw duplicate(request.iataCode());
        }
        return apply(new Airport(), request);
    }

    private Airport save(Airport airport) {
        try {
            return airports.saveAndFlush(airport);
        } catch (DataIntegrityViolationException e) {
            // Same code added, or the city deleted, by someone else at the same moment.
            throw new ConflictException("Airport " + airport.getIataCode()
                    + " could not be saved: the code was just taken or the city was just deleted");
        }
    }

    /** Checks everything before touching the entity: a changed entity would be saved even after an error. */
    private Airport apply(Airport airport, AirportRequest request) {
        // Named zones only: a fixed offset such as +05:30 would be wrong where clocks change in summer.
        if (!ZoneId.getAvailableZoneIds().contains(request.timeZone())) {
            throw new BadRequestException("Unknown time zone " + request.timeZone() + "; use e.g. Asia/Kolkata");
        }
        City city = cities.findById(request.cityId()).orElseThrow(
                () -> new ResourceNotFoundException("City not found with id " + request.cityId()));
        airport.setIataCode(request.iataCode());
        airport.setName(request.name().trim());
        airport.setTimeZone(request.timeZone());
        airport.setCity(city);
        airport.setStreet(request.street());
        airport.setPostalCode(request.postalCode());
        airport.setLatitude(request.latitude());
        airport.setLongitude(request.longitude());
        return airport;
    }

    private static ConflictException duplicate(String iataCode) {
        return new ConflictException("Airport " + iataCode + " already exists");
    }

    private static AirportResponse toResponse(Airport airport) {
        return AirportResponse.builder()
                .id(airport.getId())
                .iataCode(airport.getIataCode())
                .name(airport.getName())
                .timeZone(airport.getTimeZone())
                .city(CityService.toResponse(airport.getCity()))
                .street(airport.getStreet())
                .postalCode(airport.getPostalCode())
                .latitude(airport.getLatitude())
                .longitude(airport.getLongitude())
                .build();
    }
}
