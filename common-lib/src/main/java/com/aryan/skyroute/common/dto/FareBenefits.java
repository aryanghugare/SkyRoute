package com.aryan.skyroute.common.dto;

import lombok.Builder;

/**
 * What a fare includes besides the seat.
 */
@Builder
public record FareBenefits(
        boolean extraSeatSpace,
        boolean preferredSeatChoice,
        boolean advanceSeatSelection,
        boolean guaranteedSeatTogether,
        boolean priorityBoarding,
        boolean priorityCheckin,
        boolean fastTrackSecurity,
        boolean complimentaryMeals,
        boolean premiumMealChoice,
        boolean inFlightInternet,
        boolean inFlightEntertainment,
        boolean complimentaryBeverages,
        boolean freeDateChange,
        boolean partialRefund,
        boolean fullRefund,
        boolean loungeAccess,
        boolean airportTransfer
) {
}
