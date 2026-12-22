package com.aryan.skyroute.common.dto;

import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.SeatAvailabilityStatus;
import com.aryan.skyroute.common.enums.SeatType;
import lombok.Builder;

import java.math.BigDecimal;

/**
 * A seat on one departure, owned by seat-service. surcharge is added to the fare.
 */
@Builder
public record SeatInstanceResponse(
        Long id,
        Long flightInstanceId,
        Long seatId,
        String seatNumber,
        Integer rowNumber,
        String columnLetter,
        SeatType type,
        boolean extraLegroom,
        CabinClassType cabinClass,
        BigDecimal surcharge,
        SeatAvailabilityStatus status
) {
}
