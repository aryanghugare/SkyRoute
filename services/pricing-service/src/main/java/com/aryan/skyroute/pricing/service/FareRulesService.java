package com.aryan.skyroute.pricing.service;

import com.aryan.skyroute.common.dto.FareRulesResponse;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.pricing.dto.FareRulesRequest;
import com.aryan.skyroute.pricing.model.Fare;
import com.aryan.skyroute.pricing.model.FareRules;
import com.aryan.skyroute.pricing.repository.FareRulesRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FareRulesService {

    private final FareRulesRepository rules;
    private final FareService fares;

    public FareRulesResponse getByFare(Long fareId) {
        return FareMapper.toResponse(rules.findByFareId(fareId)
                .orElseThrow(() -> new ResourceNotFoundException("Fare " + fareId + " has no fare rules")));
    }

    public List<FareRulesResponse> listOwn(CurrentUser user) {
        return rules.findByFareAirlineIdOrderById(fares.airlineId(user)).stream()
                .map(FareMapper::toResponse).toList();
    }

    public FareRulesResponse create(CurrentUser user, FareRulesRequest request) {
        Fare fare = fares.findOwn(user, request.fareId());
        if (rules.existsByFareId(fare.getId())) {
            throw duplicate();
        }
        FareRules created = new FareRules();
        created.setFare(fare);
        try {
            return FareMapper.toResponse(rules.save(apply(created, request)));
        } catch (DataIntegrityViolationException e) {
            throw duplicate();
        }
    }

    public FareRulesResponse update(CurrentUser user, Long id, FareRulesRequest request) {
        FareRules current = findOwn(user, id);
        if (!current.getFare().getId().equals(request.fareId())) {
            throw new BadRequestException("Fare rules cannot move to another fare");
        }
        return FareMapper.toResponse(rules.save(apply(current, request)));
    }

    public void delete(CurrentUser user, Long id) {
        findOwn(user, id);
        rules.removeById(id);
    }

    private FareRules findOwn(CurrentUser user, Long id) {
        Long airlineId = fares.airlineId(user);
        return rules.findById(id).filter(x -> x.getFare().getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Fare rules not found with id " + id));
    }

    private static FareRules apply(FareRules target, FareRulesRequest request) {
        target.setRuleName(request.ruleName());
        target.setRefundable(request.refundable());
        target.setChangeable(request.changeable());
        target.setChangeFee(request.changeFee());
        target.setCancellationFee(request.cancellationFee());
        target.setRefundDeadlineDays(request.refundDeadlineDays());
        target.setChangeDeadlineHours(request.changeDeadlineHours());
        return target;
    }

    private static ConflictException duplicate() {
        return new ConflictException("This fare already has rules; edit those instead");
    }
}
