package com.aryan.skyroute.common.dto;

import com.aryan.skyroute.common.enums.CabinClassType;
import lombok.Builder;

/** A cabin of one aircraft, owned by seat-service. */
@Builder
public record CabinClassResponse(
        Long id,
        Long airlineId,
        Long aircraftId,
        CabinClassType type,
        String description,
        Integer seatPitchInches,
        Integer seatWidthInches
) {
}
