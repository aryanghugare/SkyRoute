package com.aryan.skyroute.ancillary.dto;

import com.aryan.skyroute.common.enums.AncillaryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record AncillaryRequest(
        @NotNull(message = "Type is required") AncillaryType type,
        @NotBlank(message = "Name is required") @Size(max = 100) String name,
        @Size(max = 1000) String description,
        @Size(max = 10) Map<@NotBlank @Size(max = 50) String, @NotBlank @Size(max = 200) String> details,
        int displayOrder
) {
    public AncillaryRequest {
        name = name == null ? null : name.trim();
        details = details == null ? Map.of() : details;
    }
}
