package com.aryan.skyroute.common.dto;

import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.FareType;
import lombok.Builder;

import java.math.BigDecimal;

/**
 * Price of one cabin on one flight, owned by pricing-service.
 * Money is BigDecimal everywhere: double cannot hold amounts such as 0.10 exactly.
 */
@Builder
public record FareResponse(
        Long id,
        String name,
        FareType type,
        Long flightId,
        Long cabinClassId,
        CabinClassType cabinClass,
        BigDecimal baseFare,
        BigDecimal taxesAndFees,
        BigDecimal airlineFees,
        BigDecimal totalPrice,
        String currency,
        FareBenefits benefits,
        FareRulesResponse rules,
        BaggagePolicyResponse baggagePolicy
) {
}
