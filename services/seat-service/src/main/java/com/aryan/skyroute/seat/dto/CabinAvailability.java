package com.aryan.skyroute.seat.dto;

import com.aryan.skyroute.common.enums.CabinClassType;

public record CabinAvailability(CabinClassType cabinClass, long totalSeats, long availableSeats) {
}
