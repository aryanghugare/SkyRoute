package com.aryan.skyroute.location.dto;

import java.util.List;

/** Result of a bulk import: rows that could not be added are reported, not silently dropped. */
public record BulkResult<T>(List<T> created, List<Skipped> skipped) {

    public record Skipped(String code, String reason) {
    }
}
