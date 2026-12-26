package com.aryan.skyroute.ancillary.dto;

import com.aryan.skyroute.common.enums.CoverageType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** active is true if left out. */
public record InsuranceCoverageRequest(
        @NotNull(message = "Insurance is required") Long ancillaryId,
        @NotNull(message = "Coverage type is required") CoverageType coverageType,
        @NotBlank(message = "Name is required") @Size(max = 100) String name,
        @Size(max = 1000) String description,
        @NotNull(message = "Amount is required") @Positive @Digits(integer = 9, fraction = 2)
        BigDecimal coverageAmount,
        @Size(max = 500) String claimCondition,
        @Size(max = 100) String emergencyContact,
        int displayOrder,
        Boolean active
) {
    public InsuranceCoverageRequest {
        active = active == null || active;
    }
}
