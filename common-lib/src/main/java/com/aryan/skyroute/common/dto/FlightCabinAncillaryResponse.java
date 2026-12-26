package com.aryan.skyroute.common.dto;

import com.aryan.skyroute.common.enums.AncillaryType;
import com.aryan.skyroute.common.enums.CabinClassType;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * An extra offered in one cabin of one flight, owned by ancillary-service. Its id is what a booking
 * refers to. coverages is only filled for travel insurance.
 */
@Builder
public record FlightCabinAncillaryResponse(
        Long id,
        Long flightId,
        CabinClassType cabinClass,
        Long ancillaryId,
        AncillaryType type,
        String name,
        String description,
        Map<String, String> details,
        BigDecimal price,
        int maxQuantity,
        boolean includedInFare,
        boolean available,
        List<InsuranceCoverageResponse> coverages
) {
}
