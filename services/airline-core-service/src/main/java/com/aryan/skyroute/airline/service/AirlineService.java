package com.aryan.skyroute.airline.service;

import com.aryan.skyroute.airline.dto.AirlineRequest;
import com.aryan.skyroute.airline.dto.AirlineSummary;
import com.aryan.skyroute.airline.model.Airline;
import com.aryan.skyroute.airline.repository.AirlineRepository;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.enums.AirlineStatus;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AirlineService {

    /** Which statuses each admin action may start from. BANNED is final. */
    private static final Map<AirlineStatus, Set<AirlineStatus>> ALLOWED_FROM = Map.of(
            AirlineStatus.ACTIVE, EnumSet.of(AirlineStatus.PENDING, AirlineStatus.SUSPENDED),
            AirlineStatus.SUSPENDED, EnumSet.of(AirlineStatus.ACTIVE),
            AirlineStatus.BANNED, EnumSet.of(AirlineStatus.PENDING, AirlineStatus.ACTIVE, AirlineStatus.SUSPENDED));

    private final AirlineRepository airlines;

    public AirlineResponse get(Long id) {
        return toResponse(find(id));
    }

    public AirlineResponse getByOwner(Long ownerId) {
        return toResponse(findByOwner(ownerId));
    }

    /** Unknown ids are left out. */
    public List<AirlineResponse> getAll(Collection<Long> ids) {
        return airlines.findAllById(ids).stream().map(AirlineService::toResponse).toList();
    }

    public List<AirlineSummary> listActive() {
        return airlines.findByStatusOrderByName(AirlineStatus.ACTIVE).stream()
                .map(a -> new AirlineSummary(a.getId(), a.getName(), a.getIataCode(), a.getAlliance(), a.getLogoUrl()))
                .toList();
    }

    public List<Long> listActiveIds(String alliance) {
        return airlines.findActiveIds(alliance == null ? "" : alliance.trim());
    }

    /** status and keyword are optional. */
    public PageResponse<AirlineResponse> search(AirlineStatus status, String keyword, int page, int size) {
        Set<AirlineStatus> statuses = status == null ? EnumSet.allOf(AirlineStatus.class) : EnumSet.of(status);
        return PageResponse.from(
                airlines.search(statuses, keyword == null ? "" : keyword.trim(),
                        PageRequest.of(page, size, Sort.by("name", "id"))),
                AirlineService::toResponse);
    }

    @Transactional
    public AirlineResponse register(Long ownerId, AirlineRequest request) {
        if (airlines.existsByOwnerId(ownerId)) {
            throw new ConflictException("You already registered an airline");
        }
        Airline airline = new Airline();
        airline.setOwnerId(ownerId);
        return toResponse(save(airline, request));
    }

    @Transactional
    public AirlineResponse update(Long ownerId, AirlineRequest request) {
        return toResponse(save(findByOwner(ownerId), request));
    }

    /** Only an application that was never approved can be withdrawn; later, flights and bookings refer to it. */
    @Transactional
    public void withdraw(Long ownerId) {
        Airline airline = findByOwner(ownerId);
        if (airline.getStatus() != AirlineStatus.PENDING) {
            throw new ConflictException("Only a pending airline can be deleted");
        }
        try {
            airlines.delete(airline);
            airlines.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Delete the aircraft of this airline first");
        }
    }

    @Transactional
    public AirlineResponse changeStatus(Long id, AirlineStatus status) {
        Airline airline = find(id);
        if (!ALLOWED_FROM.get(status).contains(airline.getStatus())) {
            throw new ConflictException("An airline that is " + airline.getStatus() + " cannot become " + status);
        }
        airline.setStatus(status);
        return toResponse(airline);
    }

    Airline findByOwner(Long ownerId) {
        return airlines.findByOwnerId(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("You have not registered an airline yet"));
    }

    private Airline find(Long id) {
        return airlines.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Airline not found with id " + id));
    }

    private Airline save(Airline airline, AirlineRequest request) {
        // A new airline has no id yet; -1 never matches a row, so every existing airline is checked.
        Long self = airline.getId() == null ? -1L : airline.getId();
        if (airlines.existsByIataCodeAndIdNot(request.iataCode(), self)) {
            throw new ConflictException("IATA code " + request.iataCode() + " is already taken");
        }
        if (airlines.existsByIcaoCodeAndIdNot(request.icaoCode(), self)) {
            throw new ConflictException("ICAO code " + request.icaoCode() + " is already taken");
        }
        airline.setIataCode(request.iataCode());
        airline.setIcaoCode(request.icaoCode());
        airline.setName(request.name().trim());
        airline.setAlias(request.alias());
        airline.setCountry(request.country().trim());
        airline.setLogoUrl(request.logoUrl());
        airline.setWebsite(request.website());
        airline.setAlliance(request.alliance());
        airline.setHeadquartersCityId(request.headquartersCityId());
        airline.setSupportEmail(request.supportEmail());
        airline.setSupportPhone(request.supportPhone());
        airline.setSupportHours(request.supportHours());
        try {
            return airlines.saveAndFlush(airline);
        } catch (DataIntegrityViolationException e) {
            // Someone else saved the same code (or the same owner clicked twice) at the same moment.
            throw new ConflictException("This airline or one of its codes was just registered");
        }
    }

    private static AirlineResponse toResponse(Airline airline) {
        return AirlineResponse.builder()
                .id(airline.getId())
                .iataCode(airline.getIataCode())
                .icaoCode(airline.getIcaoCode())
                .name(airline.getName())
                .alias(airline.getAlias())
                .country(airline.getCountry())
                .logoUrl(airline.getLogoUrl())
                .website(airline.getWebsite())
                .alliance(airline.getAlliance())
                .status(airline.getStatus())
                .ownerId(airline.getOwnerId())
                .headquartersCityId(airline.getHeadquartersCityId())
                .supportEmail(airline.getSupportEmail())
                .supportPhone(airline.getSupportPhone())
                .supportHours(airline.getSupportHours())
                .createdAt(airline.getCreatedAt())
                .updatedAt(airline.getUpdatedAt())
                .build();
    }
}
