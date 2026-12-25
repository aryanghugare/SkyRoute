package com.aryan.skyroute.airline.service;

import com.aryan.skyroute.airline.dto.AircraftRequest;
import com.aryan.skyroute.airline.model.Aircraft;
import com.aryan.skyroute.airline.repository.AircraftRepository;
import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.enums.AircraftStatus;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** Owners see and change only their own aircraft; someone else's looks like it does not exist. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AircraftService {

    private final AircraftRepository aircraft;
    private final AirlineService airlines;

    public List<AircraftResponse> listByOwner(Long ownerId) {
        return aircraft.findByAirlineOwnerIdOrderByCode(ownerId).stream().map(AircraftService::toResponse).toList();
    }

    public AircraftResponse getOwn(Long ownerId, Long id) {
        return toResponse(findOwn(ownerId, id));
    }

    /** For other services. */
    public AircraftResponse get(Long id) {
        return toResponse(aircraft.findById(id).orElseThrow(() -> notFound(id)));
    }

    /** For other services. Unknown ids are left out. */
    public List<AircraftResponse> getAll(Collection<Long> ids) {
        return aircraft.findAllById(ids).stream().map(AircraftService::toResponse).toList();
    }

    @Transactional
    public AircraftResponse create(Long ownerId, AircraftRequest request) {
        Aircraft created = new Aircraft();
        created.setAirline(airlines.findByOwner(ownerId));
        if (aircraft.existsByCode(request.code())) {
            throw duplicate(request);
        }
        return toResponse(save(created, request));
    }

    /** Seat changes apply to departures scheduled from now on; existing ones keep their seats. */
    @Transactional
    public AircraftResponse update(Long ownerId, Long id, AircraftRequest request) {
        Aircraft existing = findOwn(ownerId, id);
        if (aircraft.existsByCodeAndIdNot(request.code(), id)) {
            throw duplicate(request);
        }
        return toResponse(save(existing, request));
    }

    /** Kept as RETIRED instead of deleted: past flights still refer to it. */
    @Transactional
    public AircraftResponse retire(Long ownerId, Long id) {
        Aircraft existing = findOwn(ownerId, id);
        existing.setStatus(AircraftStatus.RETIRED);
        return toResponse(existing);
    }

    private Aircraft findOwn(Long ownerId, Long id) {
        return aircraft.findById(id)
                .filter(a -> a.getAirline().getOwnerId().equals(ownerId))
                .orElseThrow(() -> notFound(id));
    }

    private Aircraft save(Aircraft target, AircraftRequest request) {
        int economy = orZero(request.economySeats());
        int premium = orZero(request.premiumEconomySeats());
        int business = orZero(request.businessSeats());
        int first = orZero(request.firstClassSeats());
        if (economy + premium + business + first == 0) {
            throw new BadRequestException("Enter the seats of at least one cabin");
        }
        if (request.yearOfManufacture() != null && request.yearOfManufacture() > LocalDate.now().getYear()) {
            throw new BadRequestException("Year of manufacture is in the future");
        }
        target.setCode(request.code());
        target.setModel(request.model().trim());
        target.setManufacturer(request.manufacturer().trim());
        target.setEconomySeats(economy);
        target.setPremiumEconomySeats(premium);
        target.setBusinessSeats(business);
        target.setFirstClassSeats(first);
        target.setRangeKm(request.rangeKm());
        target.setCruisingSpeedKmh(request.cruisingSpeedKmh());
        target.setYearOfManufacture(request.yearOfManufacture());
        target.setNextMaintenanceDate(request.nextMaintenanceDate());
        target.setCurrentAirportId(request.currentAirportId());
        if (request.status() != null) {
            target.setStatus(request.status());
        }
        try {
            return aircraft.saveAndFlush(target);
        } catch (DataIntegrityViolationException e) {
            throw duplicate(request);
        }
    }

    private static int orZero(Integer seats) {
        return seats == null ? 0 : seats;
    }

    private static ConflictException duplicate(AircraftRequest request) {
        return new ConflictException("Aircraft " + request.code() + " already exists");
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Aircraft not found with id " + id);
    }

    private static AircraftResponse toResponse(Aircraft a) {
        return AircraftResponse.builder()
                .id(a.getId())
                .airlineId(a.getAirline().getId())
                .code(a.getCode())
                .model(a.getModel())
                .manufacturer(a.getManufacturer())
                .seatingCapacity(a.getSeatingCapacity())
                .economySeats(a.getEconomySeats())
                .premiumEconomySeats(a.getPremiumEconomySeats())
                .businessSeats(a.getBusinessSeats())
                .firstClassSeats(a.getFirstClassSeats())
                .rangeKm(a.getRangeKm())
                .cruisingSpeedKmh(a.getCruisingSpeedKmh())
                .yearOfManufacture(a.getYearOfManufacture())
                .nextMaintenanceDate(a.getNextMaintenanceDate())
                .currentAirportId(a.getCurrentAirportId())
                .status(a.getStatus())
                .build();
    }
}
