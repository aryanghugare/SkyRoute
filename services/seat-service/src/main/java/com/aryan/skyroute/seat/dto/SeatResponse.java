package com.aryan.skyroute.seat.dto;

import com.aryan.skyroute.common.enums.SeatType;

import java.math.BigDecimal;

public record SeatResponse(
        Long id,
        String seatNumber,
        int rowNumber,
        String columnLetter,
        SeatType type,
        boolean extraLegroom,
        boolean blocked,
        BigDecimal surcharge
) {
}
