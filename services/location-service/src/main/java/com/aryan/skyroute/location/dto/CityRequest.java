package com.aryan.skyroute.location.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/** Codes are accepted in any case and stored in upper case. */
public record CityRequest(
        @NotBlank(message = "City name is required") @Size(max = 100) String name,
        @NotNull(message = "City code is required")
        @Pattern(regexp = "[A-Za-z0-9]{2,10}", message = "City code must be 2-10 letters or digits") String cityCode,
        @NotNull(message = "Country code is required")
        @Pattern(regexp = "[A-Za-z]{2}", message = "Use the 2-letter ISO country code, e.g. IN") String countryCode,
        @NotBlank(message = "Country name is required") @Size(max = 100) String countryName,
        @Pattern(regexp = "[A-Za-z0-9-]{1,10}", message = "Region code must be 1-10 letters or digits")
        String regionCode
) {

    public CityRequest {
        cityCode = upper(cityCode);
        countryCode = upper(countryCode);
        regionCode = upper(regionCode);
    }

    static String upper(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }
}
