package com.aryan.skyroute.common.dto;

import com.aryan.skyroute.common.enums.AircraftStatus;
import lombok.Builder;

import java.time.LocalDate;

/**
 * An aircraft, owned by airline-core-service.
 */
@Builder
public record AircraftResponse(
        Long id,
        Long airlineId,
        String code,
        String model,
        String manufacturer,
        Integer seatingCapacity,
        Integer economySeats,
        Integer premiumEconomySeats,
        Integer businessSeats,
        Integer firstClassSeats,
        Integer rangeKm,
        Integer cruisingSpeedKmh,
        Integer yearOfManufacture,
        LocalDate nextMaintenanceDate,
        Long currentAirportId,
        AircraftStatus status
) {
}
