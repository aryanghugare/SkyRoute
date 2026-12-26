package com.aryan.skyroute.ancillary.service;

import com.aryan.skyroute.ancillary.dto.InsuranceCoverageRequest;
import com.aryan.skyroute.ancillary.model.Ancillary;
import com.aryan.skyroute.ancillary.model.InsuranceCoverage;
import com.aryan.skyroute.ancillary.repository.InsuranceCoverageRepository;
import com.aryan.skyroute.common.dto.InsuranceCoverageResponse;
import com.aryan.skyroute.common.enums.AncillaryType;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InsuranceCoverageService {

    private final InsuranceCoverageRepository coverages;
    private final AncillaryService ancillaries;
    private final OwnAirline ownAirline;

    /** Also those that are not active. */
    public List<InsuranceCoverageResponse> listOwn(CurrentUser user, Long ancillaryId) {
        ancillaries.findOwn(ownAirline.id(user), ancillaryId);
        return coverages.findByAncillaryIdInOrderByDisplayOrderAscNameAsc(List.of(ancillaryId)).stream()
                .map(InsuranceCoverageService::toResponse).toList();
    }

    /** Active coverages by the id of the insurance they belong to, loaded in one query. */
    Map<Long, List<InsuranceCoverageResponse>> activeByAncillary(Collection<Ancillary> extras) {
        Set<Long> insurances = extras.stream().filter(a -> a.getType() == AncillaryType.TRAVEL_PROTECTION)
                .map(Ancillary::getId).collect(Collectors.toSet());
        if (insurances.isEmpty()) {
            return Map.of();
        }
        return coverages.findByAncillaryIdInOrderByDisplayOrderAscNameAsc(insurances).stream()
                .filter(InsuranceCoverage::isActive).map(InsuranceCoverageService::toResponse)
                .collect(Collectors.groupingBy(InsuranceCoverageResponse::ancillaryId));
    }

    public InsuranceCoverageResponse create(CurrentUser user, InsuranceCoverageRequest request) {
        return createAll(user, List.of(request)).getFirst();
    }

    /** All of them or none: saveAll is one transaction. */
    public List<InsuranceCoverageResponse> createAll(CurrentUser user, List<InsuranceCoverageRequest> requests) {
        Long airlineId = ownAirline.id(user);
        List<InsuranceCoverage> created = requests.stream().map(request -> {
            Ancillary insurance = ancillaries.findOwn(airlineId, request.ancillaryId());
            if (insurance.getType() != AncillaryType.TRAVEL_PROTECTION) {
                throw new BadRequestException(insurance.getName() + " is not a travel insurance");
            }
            InsuranceCoverage coverage = new InsuranceCoverage();
            coverage.setAncillary(insurance);
            return apply(coverage, request);
        }).toList();
        return save(created);
    }

    public InsuranceCoverageResponse update(CurrentUser user, Long id, InsuranceCoverageRequest request) {
        InsuranceCoverage coverage = findOwn(user, id);
        if (!coverage.getAncillary().getId().equals(request.ancillaryId())) {
            throw new BadRequestException("A coverage cannot move to another insurance");
        }
        return save(List.of(apply(coverage, request))).getFirst();
    }

    public void delete(CurrentUser user, Long id) {
        coverages.delete(findOwn(user, id));
    }

    private List<InsuranceCoverageResponse> save(List<InsuranceCoverage> changed) {
        try {
            coverages.saveAll(changed);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("An insurance can have each type of coverage only once");
        }
        return changed.stream().map(InsuranceCoverageService::toResponse).toList();
    }

    private InsuranceCoverage findOwn(CurrentUser user, Long id) {
        Long airlineId = ownAirline.id(user);
        return coverages.findById(id).filter(c -> c.getAncillary().getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Coverage not found with id " + id));
    }

    private static InsuranceCoverage apply(InsuranceCoverage coverage, InsuranceCoverageRequest request) {
        coverage.setCoverageType(request.coverageType());
        coverage.setName(request.name());
        coverage.setDescription(request.description());
        coverage.setCoverageAmount(request.coverageAmount());
        coverage.setClaimCondition(request.claimCondition());
        coverage.setEmergencyContact(request.emergencyContact());
        coverage.setDisplayOrder(request.displayOrder());
        coverage.setActive(request.active());
        return coverage;
    }

    private static InsuranceCoverageResponse toResponse(InsuranceCoverage c) {
        return InsuranceCoverageResponse.builder()
                .id(c.getId())
                .ancillaryId(c.getAncillary().getId())
                .coverageType(c.getCoverageType())
                .name(c.getName())
                .description(c.getDescription())
                .coverageAmount(c.getCoverageAmount())
                .claimCondition(c.getClaimCondition())
                .emergencyContact(c.getEmergencyContact())
                .displayOrder(c.getDisplayOrder())
                .active(c.isActive())
                .build();
    }
}
