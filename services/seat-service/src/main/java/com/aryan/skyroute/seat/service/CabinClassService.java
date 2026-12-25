package com.aryan.skyroute.seat.service;

import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.CabinClassResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.seat.client.AirlineClient;
import com.aryan.skyroute.seat.dto.CabinClassRequest;
import com.aryan.skyroute.seat.model.CabinClass;
import com.aryan.skyroute.seat.repository.CabinClassRepository;
import com.aryan.skyroute.seat.repository.SeatMapRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CabinClassService {

    private final CabinClassRepository cabins;
    private final SeatMapRepository seatMaps;
    private final AirlineClient airlines;
    private final TransactionTemplate transaction;

    /** For other services. */
    public CabinClassResponse get(Long id) {
        return toResponse(cabins.findById(id).orElseThrow(() -> notFound(id)));
    }

    public CabinClassResponse getOwn(CurrentUser user, Long id) {
        return toResponse(findOwn(airlineId(user), id));
    }

    public List<CabinClassResponse> listOwn(CurrentUser user, Long aircraftId) {
        ownAircraft(airlineId(user), aircraftId);
        return cabins.findByAircraftId(aircraftId).stream()
                .sorted(Comparator.comparing(CabinClass::getType))
                .map(CabinClassService::toResponse).toList();
    }

    public CabinClassResponse create(CurrentUser user, CabinClassRequest request) {
        Long airlineId = airlineId(user);
        AircraftResponse aircraft = ownAircraft(airlineId, request.aircraftId());
        if (seatsIn(aircraft, request.type()) == 0) {
            throw new BadRequestException("Aircraft " + aircraft.code() + " has no " + request.type() + " seats");
        }
        if (cabins.existsByAircraftIdAndType(aircraft.id(), request.type())) {
            throw duplicate(request);
        }
        CabinClass cabin = new CabinClass();
        cabin.setAirlineId(airlineId);
        cabin.setAircraftId(aircraft.id());
        cabin.setType(request.type());
        try {
            return toResponse(cabins.save(apply(cabin, request)));
        } catch (DataIntegrityViolationException e) {
            throw duplicate(request);
        }
    }

    /** Aircraft and type stay as they are; only the description and sizes change. */
    public CabinClassResponse update(CurrentUser user, Long id, CabinClassRequest request) {
        CabinClass cabin = findOwn(airlineId(user), id);
        if (cabin.getType() != request.type() || !cabin.getAircraftId().equals(request.aircraftId())) {
            throw new BadRequestException("Aircraft and type of a cabin cannot change; create a new one instead");
        }
        return toResponse(cabins.save(apply(cabin, request)));
    }

    /** Deletes the seat map too. Departures keep their seats: they have their own copy. */
    public void delete(CurrentUser user, Long id) {
        CabinClass cabin = findOwn(airlineId(user), id);
        transaction.executeWithoutResult(tx -> {
            seatMaps.deleteByCabinClassId(id);
            seatMaps.flush();
            cabins.delete(cabin);
        });
    }

    Long airlineId(CurrentUser user) {
        return airlines.getAirlineByOwner(user.id()).id();
    }

    /** Someone else's cabin looks like it does not exist. */
    CabinClass findOwn(Long airlineId, Long id) {
        return cabins.findById(id).filter(c -> c.getAirlineId().equals(airlineId)).orElseThrow(() -> notFound(id));
    }

    AircraftResponse ownAircraft(Long airlineId, Long aircraftId) {
        AircraftResponse aircraft = airlines.getAircraft(aircraftId);
        if (!aircraft.airlineId().equals(airlineId)) {
            throw new ResourceNotFoundException("Aircraft not found with id " + aircraftId);
        }
        return aircraft;
    }

    static int seatsIn(AircraftResponse aircraft, CabinClassType type) {
        return switch (type) {
            case ECONOMY -> aircraft.economySeats();
            case PREMIUM_ECONOMY -> aircraft.premiumEconomySeats();
            case BUSINESS -> aircraft.businessSeats();
            case FIRST -> aircraft.firstClassSeats();
        };
    }

    private static CabinClass apply(CabinClass cabin, CabinClassRequest request) {
        cabin.setDescription(request.description());
        cabin.setSeatPitchInches(request.seatPitchInches());
        cabin.setSeatWidthInches(request.seatWidthInches());
        return cabin;
    }

    private static ConflictException duplicate(CabinClassRequest request) {
        return new ConflictException("This aircraft already has its " + request.type() + " cabin");
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Cabin class not found with id " + id);
    }

    private static CabinClassResponse toResponse(CabinClass c) {
        return CabinClassResponse.builder()
                .id(c.getId())
                .airlineId(c.getAirlineId())
                .aircraftId(c.getAircraftId())
                .type(c.getType())
                .description(c.getDescription())
                .seatPitchInches(c.getSeatPitchInches())
                .seatWidthInches(c.getSeatWidthInches())
                .build();
    }
}
