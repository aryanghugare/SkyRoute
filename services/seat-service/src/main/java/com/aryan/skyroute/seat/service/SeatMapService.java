package com.aryan.skyroute.seat.service;

import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.seat.dto.SeatMapRequest;
import com.aryan.skyroute.seat.dto.SeatMapResponse;
import com.aryan.skyroute.seat.dto.SeatResponse;
import com.aryan.skyroute.seat.dto.SeatUpdateRequest;
import com.aryan.skyroute.seat.model.CabinClass;
import com.aryan.skyroute.seat.model.Seat;
import com.aryan.skyroute.seat.model.SeatMap;
import com.aryan.skyroute.seat.repository.SeatMapRepository;
import com.aryan.skyroute.seat.repository.SeatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Changes apply to departures created from now on; existing ones have their own copy of the seats. */
@Service
@RequiredArgsConstructor
public class SeatMapService {

    private final SeatMapRepository seatMaps;
    private final SeatRepository seats;
    private final CabinClassService cabins;
    private final TransactionTemplate transaction;

    public SeatMapResponse getOwn(CurrentUser user, Long id) {
        return toResponse(findOwn(cabins.airlineId(user), id));
    }

    public SeatMapResponse getOwnByCabin(CurrentUser user, Long cabinClassId) {
        cabins.findOwn(cabins.airlineId(user), cabinClassId);
        return toResponse(seatMaps.findByCabinClassId(cabinClassId)
                .orElseThrow(() -> new ResourceNotFoundException("This cabin has no seat map yet")));
    }

    public SeatMapResponse create(CurrentUser user, SeatMapRequest request) {
        CabinClass cabin = cabins.findOwn(cabins.airlineId(user), request.cabinClassId());
        AircraftResponse aircraft = cabins.ownAircraft(cabin.getAirlineId(), cabin.getAircraftId());
        return transaction.execute(tx -> {
            seatMaps.lockAircraft(aircraft.id());
            if (seatMaps.existsByCabinClassId(cabin.getId())) {
                throw new ConflictException("This cabin already has a seat map; change that one instead");
            }
            SeatMap map = new SeatMap();
            map.setCabinClass(cabin);
            return toResponse(rebuild(map, aircraft, request));
        });
    }

    /** Replaces the layout: all seats are generated again, so changes to single seats are lost. */
    public SeatMapResponse replace(CurrentUser user, Long id, SeatMapRequest request) {
        Long airlineId = cabins.airlineId(user);
        CabinClass cabin = findOwn(airlineId, id).getCabinClass();
        if (!cabin.getId().equals(request.cabinClassId())) {
            throw new BadRequestException("A seat map cannot move to another cabin");
        }
        AircraftResponse aircraft = cabins.ownAircraft(airlineId, cabin.getAircraftId());
        return transaction.execute(tx -> {
            seatMaps.lockAircraft(aircraft.id());
            SeatMap map = findOwn(airlineId, id);
            map.getSeats().clear();
            // Deletes first: the new seats reuse the same numbers.
            seatMaps.flush();
            return toResponse(rebuild(map, aircraft, request));
        });
    }

    public void delete(CurrentUser user, Long id) {
        SeatMap map = findOwn(cabins.airlineId(user), id);
        seatMaps.delete(map);
    }

    public SeatResponse updateSeat(CurrentUser user, Long seatId, SeatUpdateRequest request) {
        Long airlineId = cabins.airlineId(user);
        Seat seat = seats.findById(seatId)
                .filter(s -> s.getSeatMap().getCabinClass().getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found with id " + seatId));
        seat.setExtraLegroom(request.extraLegroom());
        seat.setBlocked(request.blocked());
        seat.setSurcharge(request.surcharge());
        return toResponse(seats.save(seat));
    }

    private SeatMap findOwn(Long airlineId, Long id) {
        return seatMaps.findById(id)
                .filter(m -> m.getCabinClass().getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Seat map not found with id " + id));
    }

    private SeatMap rebuild(SeatMap map, AircraftResponse aircraft, SeatMapRequest request) {
        SeatLayout layout = new SeatLayout(request.layout());
        CabinClassType type = map.getCabinClass().getType();
        int seatCount = layout.seatsPerRow() * request.totalRows();
        int capacity = CabinClassService.seatsIn(aircraft, type);
        if (seatCount > capacity) {
            throw new BadRequestException("The map has " + seatCount + " seats, but " + aircraft.code() + " has only "
                    + capacity + " in " + type);
        }
        map.setName(request.name().trim());
        map.setLayout(request.layout());
        map.setFirstRow(request.firstRow());
        map.setTotalRows(request.totalRows());
        rejectSharedRows(map, aircraft);
        if (!request.extraLegroomRows().stream().allMatch(r -> r >= map.getFirstRow() && r <= map.getLastRow())) {
            throw new BadRequestException("Extra legroom rows must be between " + map.getFirstRow() + " and "
                    + map.getLastRow());
        }
        map.getSeats().addAll(layout.generate(map, request));
        return seatMaps.saveAndFlush(map);
    }

    /** Row numbers are unique in an aircraft, otherwise two cabins would both have a seat 1A. */
    private void rejectSharedRows(SeatMap map, AircraftResponse aircraft) {
        for (SeatMap other : seatMaps.findByCabinClassAircraftId(aircraft.id())) {
            boolean same = other.getCabinClass().getId().equals(map.getCabinClass().getId());
            if (!same && map.getFirstRow() <= other.getLastRow() && other.getFirstRow() <= map.getLastRow()) {
                throw new ConflictException("Rows " + other.getFirstRow() + " to " + other.getLastRow()
                        + " already belong to " + other.getCabinClass().getType());
            }
        }
    }

    private static SeatMapResponse toResponse(SeatMap m) {
        return new SeatMapResponse(m.getId(), m.getCabinClass().getId(), m.getCabinClass().getType(), m.getName(),
                m.getLayout(), m.getFirstRow(), m.getTotalRows(),
                m.getSeats().stream().map(SeatMapService::toResponse).toList());
    }

    private static SeatResponse toResponse(Seat s) {
        return new SeatResponse(s.getId(), s.getSeatNumber(), s.getRowNumber(), s.getColumnLetter(), s.getType(),
                s.isExtraLegroom(), s.isBlocked(), s.getSurcharge());
    }
}
