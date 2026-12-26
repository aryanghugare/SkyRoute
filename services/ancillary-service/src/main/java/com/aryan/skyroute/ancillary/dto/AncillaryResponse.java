package com.aryan.skyroute.ancillary.dto;

import com.aryan.skyroute.common.enums.AncillaryType;
import lombok.Builder;

import java.util.Map;

@Builder
public record AncillaryResponse(
        Long id,
        AncillaryType type,
        String name,
        String description,
        Map<String, String> details,
        int displayOrder
) {
}
