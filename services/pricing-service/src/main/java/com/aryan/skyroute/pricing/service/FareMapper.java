package com.aryan.skyroute.pricing.service;

import com.aryan.skyroute.common.dto.BaggagePolicyResponse;
import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.dto.FareRulesResponse;
import com.aryan.skyroute.pricing.model.BaggagePolicy;
import com.aryan.skyroute.pricing.model.Fare;
import com.aryan.skyroute.pricing.model.FareRules;

final class FareMapper {

    /** SkyRoute sells in one currency. */
    static final String CURRENCY = "INR";

    private FareMapper() {
    }

    static FareResponse toResponse(Fare f) {
        return FareResponse.builder()
                .id(f.getId())
                .name(f.getName())
                .type(f.getType())
                .flightId(f.getFlightId())
                .cabinClassId(f.getCabinClassId())
                .cabinClass(f.getCabinClass())
                .baseFare(f.getBaseFare())
                .taxesAndFees(f.getTaxesAndFees())
                .airlineFees(f.getAirlineFees())
                .totalPrice(f.getTotalPrice())
                .currency(CURRENCY)
                .benefits(f.getBenefits())
                .rules(f.getRules() == null ? null : toResponse(f.getRules()))
                .baggagePolicy(f.getBaggagePolicy() == null ? null : toResponse(f.getBaggagePolicy()))
                .build();
    }

    static FareRulesResponse toResponse(FareRules r) {
        return FareRulesResponse.builder()
                .id(r.getId())
                .fareId(r.getFare().getId())
                .ruleName(r.getRuleName())
                .refundable(r.isRefundable())
                .changeable(r.isChangeable())
                .changeFee(r.getChangeFee())
                .cancellationFee(r.getCancellationFee())
                .refundDeadlineDays(r.getRefundDeadlineDays())
                .changeDeadlineHours(r.getChangeDeadlineHours())
                .build();
    }

    static BaggagePolicyResponse toResponse(BaggagePolicy b) {
        return BaggagePolicyResponse.builder()
                .id(b.getId())
                .fareId(b.getFare().getId())
                .name(b.getName())
                .description(b.getDescription())
                .cabinPieces(b.getCabinPieces())
                .cabinWeightPerPiece(b.getCabinWeightPerPiece())
                .checkInPieces(b.getCheckInPieces())
                .checkInWeightPerPiece(b.getCheckInWeightPerPiece())
                .priorityBaggage(b.isPriorityBaggage())
                .build();
    }
}
