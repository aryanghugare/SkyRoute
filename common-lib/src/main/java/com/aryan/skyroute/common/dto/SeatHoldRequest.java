package com.aryan.skyroute.common.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * booking-service asks seat-service to keep seats for one booking while the traveler pays.
 *
 * @param holder  the reference of the booking; the same holder can ask again without a conflict
 * @param seconds after this time the seats are free again by themselves
 */
public record SeatHoldRequest(
        @NotBlank @Size(max = 20) String holder,
        @NotNull Long flightInstanceId,
        @NotEmpty @Size(max = 9) Set<Long> seatInstanceIds,
        @Min(1) @Max(3600) long seconds
) {
}
