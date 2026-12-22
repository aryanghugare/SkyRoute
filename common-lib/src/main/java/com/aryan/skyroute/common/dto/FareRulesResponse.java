package com.aryan.skyroute.common.dto;

import lombok.Builder;

import java.math.BigDecimal;

/**
 * Change and cancellation rules of a fare, owned by pricing-service.
 */
@Builder
public record FareRulesResponse(
        Long id,
        Long fareId,
        String ruleName,
        boolean refundable,
        boolean changeable,
        BigDecimal changeFee,
        BigDecimal cancellationFee,
        Integer refundDeadlineDays,
        Integer changeDeadlineHours
) {
}
