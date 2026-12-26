package com.aryan.skyroute.common.dto;

import com.aryan.skyroute.common.enums.CoverageType;
import lombok.Builder;

import java.math.BigDecimal;

/** One thing a travel insurance pays for, owned by ancillary-service. */
@Builder
public record InsuranceCoverageResponse(
        Long id,
        Long ancillaryId,
        CoverageType coverageType,
        String name,
        String description,
        BigDecimal coverageAmount,
        String claimCondition,
        String emergencyContact,
        int displayOrder,
        boolean active
) {
}
