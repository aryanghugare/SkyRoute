package com.aryan.skyroute.common.dto;

import lombok.Builder;

/**
 * A city, owned by location-service.
 */
@Builder
public record CityResponse(
        Long id,
        String name,
        String cityCode,
        String countryCode,
        String countryName,
        String regionCode
) {
}
