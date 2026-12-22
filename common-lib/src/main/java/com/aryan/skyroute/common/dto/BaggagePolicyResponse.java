package com.aryan.skyroute.common.dto;

import lombok.Builder;

import java.math.BigDecimal;

/**
 * Baggage allowance of a fare, owned by pricing-service. Weights are in kg.
 */
@Builder
public record BaggagePolicyResponse(
        Long id,
        Long fareId,
        String name,
        String description,
        Integer cabinPieces,
        BigDecimal cabinWeightPerPiece,
        Integer checkInPieces,
        BigDecimal checkInWeightPerPiece,
        boolean priorityBaggage
) {
}
