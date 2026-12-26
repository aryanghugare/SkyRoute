package com.aryan.skyroute.pricing.service;

import com.aryan.skyroute.common.dto.BaggagePolicyResponse;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.pricing.dto.BaggagePolicyRequest;
import com.aryan.skyroute.pricing.model.BaggagePolicy;
import com.aryan.skyroute.pricing.model.Fare;
import com.aryan.skyroute.pricing.repository.BaggagePolicyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BaggagePolicyService {

    private final BaggagePolicyRepository policies;
    private final FareService fares;

    public BaggagePolicyResponse getByFare(Long fareId) {
        return FareMapper.toResponse(policies.findByFareId(fareId)
                .orElseThrow(() -> new ResourceNotFoundException("Fare " + fareId + " has no baggage policy")));
    }

    public List<BaggagePolicyResponse> listOwn(CurrentUser user) {
        return policies.findByFareAirlineIdOrderById(fares.airlineId(user)).stream()
                .map(FareMapper::toResponse).toList();
    }

    public BaggagePolicyResponse create(CurrentUser user, BaggagePolicyRequest request) {
        Fare fare = fares.findOwn(user, request.fareId());
        if (policies.existsByFareId(fare.getId())) {
            throw duplicate();
        }
        BaggagePolicy created = new BaggagePolicy();
        created.setFare(fare);
        try {
            return FareMapper.toResponse(policies.save(apply(created, request)));
        } catch (DataIntegrityViolationException e) {
            throw duplicate();
        }
    }

    public BaggagePolicyResponse update(CurrentUser user, Long id, BaggagePolicyRequest request) {
        BaggagePolicy current = findOwn(user, id);
        if (!current.getFare().getId().equals(request.fareId())) {
            throw new BadRequestException("Baggage policy cannot move to another fare");
        }
        return FareMapper.toResponse(policies.save(apply(current, request)));
    }

    public void delete(CurrentUser user, Long id) {
        findOwn(user, id);
        policies.removeById(id);
    }

    private BaggagePolicy findOwn(CurrentUser user, Long id) {
        Long airlineId = fares.airlineId(user);
        return policies.findById(id).filter(x -> x.getFare().getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Baggage policy not found with id " + id));
    }

    private static BaggagePolicy apply(BaggagePolicy target, BaggagePolicyRequest request) {
        target.setName(request.name());
        target.setDescription(request.description());
        target.setCabinPieces(request.cabinPieces());
        target.setCabinWeightPerPiece(request.cabinWeightPerPiece());
        target.setCheckInPieces(request.checkInPieces());
        target.setCheckInWeightPerPiece(request.checkInWeightPerPiece());
        target.setPriorityBaggage(request.priorityBaggage());
        return target;
    }

    private static ConflictException duplicate() {
        return new ConflictException("This fare already has a baggage policy; edit that instead");
    }
}
