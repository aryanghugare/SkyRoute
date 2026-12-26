package com.aryan.skyroute.ancillary.service;

import com.aryan.skyroute.ancillary.dto.AncillaryRequest;
import com.aryan.skyroute.ancillary.dto.AncillaryResponse;
import com.aryan.skyroute.ancillary.model.Ancillary;
import com.aryan.skyroute.ancillary.repository.AncillaryRepository;
import com.aryan.skyroute.ancillary.repository.FlightCabinAncillaryRepository;
import com.aryan.skyroute.ancillary.repository.InsuranceCoverageRepository;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AncillaryService {

    private final AncillaryRepository ancillaries;
    private final FlightCabinAncillaryRepository offers;
    private final InsuranceCoverageRepository coverages;
    private final OwnAirline ownAirline;

    public List<AncillaryResponse> listOwn(CurrentUser user) {
        return ancillaries.findByAirlineIdOrderByDisplayOrderAscNameAsc(ownAirline.id(user)).stream()
                .map(AncillaryService::toResponse).toList();
    }

    public AncillaryResponse getOwn(CurrentUser user, Long id) {
        return toResponse(findOwn(ownAirline.id(user), id));
    }

    public AncillaryResponse create(CurrentUser user, AncillaryRequest request) {
        Ancillary created = new Ancillary();
        created.setAirlineId(ownAirline.id(user));
        return save(created, request);
    }

    public AncillaryResponse update(CurrentUser user, Long id, AncillaryRequest request) {
        Ancillary current = findOwn(ownAirline.id(user), id);
        if (current.getType() != request.type() && coverages.existsByAncillaryId(id)) {
            throw new ConflictException(current.getName() + " has insurance coverages; delete them to change its type");
        }
        return save(current, request);
    }

    public void delete(CurrentUser user, Long id) {
        Ancillary current = findOwn(ownAirline.id(user), id);
        if (offers.existsByAncillaryId(id)) {
            throw new ConflictException("Flights still offer " + current.getName()
                    + "; take it off those flights first");
        }
        ancillaries.delete(current);
    }

    /** Another airline's extra looks like it does not exist. */
    Ancillary findOwn(Long airlineId, Long id) {
        return ancillaries.findById(id).filter(x -> x.getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Extra not found with id " + id));
    }

    private AncillaryResponse save(Ancillary target, AncillaryRequest request) {
        target.setType(request.type());
        target.setName(request.name());
        target.setDescription(request.description());
        target.setDetails(request.details());
        target.setDisplayOrder(request.displayOrder());
        try {
            return toResponse(ancillaries.save(target));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("You already have an extra named " + request.name());
        }
    }

    private static AncillaryResponse toResponse(Ancillary x) {
        return AncillaryResponse.builder()
                .id(x.getId())
                .type(x.getType())
                .name(x.getName())
                .description(x.getDescription())
                .details(x.getDetails())
                .displayOrder(x.getDisplayOrder())
                .build();
    }
}
