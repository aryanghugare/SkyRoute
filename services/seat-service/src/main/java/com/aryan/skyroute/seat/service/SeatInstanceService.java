package com.aryan.skyroute.seat.service;

import com.aryan.skyroute.common.dto.SeatInstanceResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.SeatAvailabilityStatus;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.seat.dto.CabinAvailability;
import com.aryan.skyroute.seat.model.CabinClass;
import com.aryan.skyroute.seat.model.Seat;
import com.aryan.skyroute.seat.model.SeatInstance;
import com.aryan.skyroute.seat.model.SeatMap;
import com.aryan.skyroute.seat.repository.SeatInstanceRepository;
import com.aryan.skyroute.seat.repository.SeatMapRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SeatInstanceService {

    private final SeatInstanceRepository seatInstances;
    private final SeatMapRepository seatMaps;

    /** cabinClass is optional. Empty while the seats of a new departure are still being created. */
    public List<SeatInstanceResponse> list(Long flightInstanceId, CabinClassType cabinClass) {
        return seatInstances.findByFlightInstanceIdOrderByRowNumberAscColumnLetterAsc(flightInstanceId).stream()
                .filter(s -> cabinClass == null || s.getCabinClass() == cabinClass)
                .map(SeatInstanceService::toResponse).toList();
    }

    public List<CabinAvailability> cabins(Long flightInstanceId) {
        Map<CabinClassType, List<SeatInstance>> byCabin =
                seatInstances.findByFlightInstanceIdOrderByRowNumberAscColumnLetterAsc(flightInstanceId).stream()
                        .collect(Collectors.groupingBy(SeatInstance::getCabinClass, TreeMap::new, Collectors.toList()));
        return byCabin.entrySet().stream().map(cabin -> new CabinAvailability(cabin.getKey(), cabin.getValue().size(),
                cabin.getValue().stream().filter(s -> s.getStatus() == SeatAvailabilityStatus.AVAILABLE).count()))
                .toList();
    }

    public List<SeatInstanceResponse> getAll(Collection<Long> ids) {
        return seatInstances.findAllById(ids).stream().map(SeatInstanceService::toResponse).toList();
    }

    /** Free seats per departure. A departure without seats in the cabin is left out. */
    public Map<Long, Long> countFree(Collection<Long> flightInstanceIds, CabinClassType cabinClass) {
        Set<CabinClassType> cabins =
                cabinClass == null ? EnumSet.allOf(CabinClassType.class) : EnumSet.of(cabinClass);
        return seatInstances.countFree(flightInstanceIds, cabins).stream().collect(Collectors.toMap(
                SeatInstanceRepository.FreeSeats::getFlightInstanceId, SeatInstanceRepository.FreeSeats::getFree));
    }

    /** Which of these departures have at least one held or booked seat. */
    public Set<Long> findWithBookings(Collection<Long> flightInstanceIds) {
        return seatInstances.findWithBookings(flightInstanceIds);
    }

    /**
     * Copies the seat maps of the aircraft for one departure. Cabins that already have their seats are
     * skipped, so it is safe to run again: Kafka can deliver an event twice.
     */
    @Transactional
    public int createSeats(Long flightInstanceId, Long aircraftId) {
        List<SeatInstance> created = new ArrayList<>();
        for (SeatMap map : seatMaps.findByCabinClassAircraftId(aircraftId)) {
            CabinClass cabin = map.getCabinClass();
            if (seatInstances.existsByFlightInstanceIdAndCabinClass(flightInstanceId, cabin.getType())) {
                continue;
            }
            for (Seat seat : map.getSeats()) {
                SeatInstance instance = new SeatInstance();
                instance.setFlightInstanceId(flightInstanceId);
                instance.setAirlineId(cabin.getAirlineId());
                instance.setSeatId(seat.getId());
                instance.setSeatNumber(seat.getSeatNumber());
                instance.setRowNumber(seat.getRowNumber());
                instance.setColumnLetter(seat.getColumnLetter());
                instance.setType(seat.getType());
                instance.setExtraLegroom(seat.isExtraLegroom());
                instance.setCabinClass(cabin.getType());
                instance.setSurcharge(seat.getSurcharge());
                instance.setStatus(seat.isBlocked()
                        ? SeatAvailabilityStatus.BLOCKED : SeatAvailabilityStatus.AVAILABLE);
                created.add(instance);
            }
        }
        seatInstances.saveAllAndFlush(created);
        return created.size();
    }

    /**
     * These seats are sold. Safe to run again. booking-service has already made sure that nobody else has
     * them, so a seat the airline blocked in the meantime goes to the traveler, who paid for it.
     */
    @Transactional
    public void markBooked(String bookingReference, Collection<Long> ids) {
        for (SeatInstance seat : seatInstances.findAllById(ids)) {
            if (seat.getStatus() == SeatAvailabilityStatus.BLOCKED) {
                log.warn("Booking {} has seat {} of departure {}, which the airline had blocked",
                        bookingReference, seat.getSeatNumber(), seat.getFlightInstanceId());
            }
            seat.setStatus(SeatAvailabilityStatus.BOOKED);
        }
    }

    /** Takes a free seat off sale or puts it back. Held and booked seats belong to a traveler. */
    @Transactional
    public SeatInstanceResponse setBlocked(Long airlineId, Long id, boolean blocked) {
        SeatInstance seat = seatInstances.findById(id)
                .filter(s -> s.getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found with id " + id));
        if (seat.getStatus() == SeatAvailabilityStatus.HELD || seat.getStatus() == SeatAvailabilityStatus.BOOKED) {
            throw taken(seat);
        }
        seat.setStatus(blocked ? SeatAvailabilityStatus.BLOCKED : SeatAvailabilityStatus.AVAILABLE);
        try {
            return toResponse(seatInstances.saveAndFlush(seat));
        } catch (OptimisticLockingFailureException e) {
            throw taken(seat);
        }
    }

    private static ConflictException taken(SeatInstance seat) {
        return new ConflictException("Seat " + seat.getSeatNumber() + " was just taken by a traveler");
    }

    private static SeatInstanceResponse toResponse(SeatInstance s) {
        return SeatInstanceResponse.builder()
                .id(s.getId())
                .flightInstanceId(s.getFlightInstanceId())
                .seatId(s.getSeatId())
                .seatNumber(s.getSeatNumber())
                .rowNumber(s.getRowNumber())
                .columnLetter(s.getColumnLetter())
                .type(s.getType())
                .extraLegroom(s.isExtraLegroom())
                .cabinClass(s.getCabinClass())
                .surcharge(s.getSurcharge())
                .status(s.getStatus())
                .build();
    }
}
