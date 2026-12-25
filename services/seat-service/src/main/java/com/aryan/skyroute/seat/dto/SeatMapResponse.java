package com.aryan.skyroute.seat.dto;

import com.aryan.skyroute.common.enums.CabinClassType;

import java.util.List;

public record SeatMapResponse(
        Long id,
        Long cabinClassId,
        CabinClassType cabinClass,
        String name,
        String layout,
        int firstRow,
        int totalRows,
        List<SeatResponse> seats
) {
}
