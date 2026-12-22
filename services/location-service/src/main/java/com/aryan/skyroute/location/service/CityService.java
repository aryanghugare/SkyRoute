package com.aryan.skyroute.location.service;

import com.aryan.skyroute.common.dto.CityResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.location.config.CacheConfig;
import com.aryan.skyroute.location.dto.BulkResult;
import com.aryan.skyroute.location.dto.CityRequest;
import com.aryan.skyroute.location.model.City;
import com.aryan.skyroute.location.repository.AirportRepository;
import com.aryan.skyroute.location.repository.CityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CityService {

    private final CityRepository cities;
    private final AirportRepository airports;

    public CityResponse get(Long id) {
        return toResponse(find(id));
    }

    public PageResponse<CityResponse> list(int page, int size) {
        return PageResponse.from(cities.findAll(byName(page, size)), CityService::toResponse);
    }

    public PageResponse<CityResponse> search(String keyword, int page, int size) {
        return PageResponse.from(cities.search(keyword.trim(), byName(page, size)), CityService::toResponse);
    }

    public PageResponse<CityResponse> listByCountry(String countryCode, int page, int size) {
        return PageResponse.from(
                cities.findByCountryCode(countryCode.toUpperCase(Locale.ROOT), byName(page, size)),
                CityService::toResponse);
    }

    public boolean exists(String cityCode) {
        return cities.existsByCityCode(cityCode.toUpperCase(Locale.ROOT));
    }

    @Transactional
    public CityResponse create(CityRequest request) {
        if (cities.existsByCityCode(request.cityCode())) {
            throw duplicate(request);
        }
        return toResponse(save(apply(new City(), request), request));
    }

    @Transactional
    public BulkResult<CityResponse> createAll(List<CityRequest> requests) {
        List<CityResponse> created = new ArrayList<>();
        List<BulkResult.Skipped> skipped = new ArrayList<>();
        for (CityRequest request : requests) {
            if (cities.existsByCityCode(request.cityCode())) {
                skipped.add(new BulkResult.Skipped(request.cityCode(), "already exists"));
            } else {
                created.add(toResponse(save(apply(new City(), request), request)));
            }
        }
        return new BulkResult<>(created, skipped);
    }

    /** Cached airports contain their city, so they are cleared too. */
    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.AIRPORT, CacheConfig.AIRPORT_LIST}, allEntries = true)
    public CityResponse update(Long id, CityRequest request) {
        City city = find(id);
        if (cities.existsByCityCodeAndIdNot(request.cityCode(), id)) {
            throw duplicate(request);
        }
        return toResponse(save(apply(city, request), request));
    }

    @Transactional
    public void delete(Long id) {
        City city = find(id);
        if (airports.existsByCityId(id)) {
            throw hasAirports(city);
        }
        try {
            cities.delete(city);
            cities.flush();
        } catch (DataIntegrityViolationException e) {
            // An airport was added in between: the foreign key decides.
            throw hasAirports(city);
        }
    }

    private City find(Long id) {
        return cities.findById(id).orElseThrow(() -> new ResourceNotFoundException("City not found with id " + id));
    }

    private City save(City city, CityRequest request) {
        try {
            return cities.saveAndFlush(city);
        } catch (DataIntegrityViolationException e) {
            // Same code added by someone else at the same moment: the unique constraint decides.
            throw duplicate(request);
        }
    }

    private static City apply(City city, CityRequest request) {
        city.setName(request.name().trim());
        city.setCityCode(request.cityCode());
        city.setCountryCode(request.countryCode());
        city.setCountryName(request.countryName().trim());
        city.setRegionCode(request.regionCode());
        return city;
    }

    private static ConflictException duplicate(CityRequest request) {
        return new ConflictException("City code " + request.cityCode() + " already exists");
    }

    private static ConflictException hasAirports(City city) {
        return new ConflictException(city.getName() + " still has airports; delete or move them first");
    }

    private static PageRequest byName(int page, int size) {
        // id as well: two cities can share a name, and pages must not overlap
        return PageRequest.of(page, size, Sort.by("name", "id"));
    }

    static CityResponse toResponse(City city) {
        return CityResponse.builder()
                .id(city.getId())
                .name(city.getName())
                .cityCode(city.getCityCode())
                .countryCode(city.getCountryCode())
                .countryName(city.getCountryName())
                .regionCode(city.getRegionCode())
                .build();
    }
}
