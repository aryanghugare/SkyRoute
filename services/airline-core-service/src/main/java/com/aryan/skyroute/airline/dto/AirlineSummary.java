package com.aryan.skyroute.airline.dto;

/** What a filter or dropdown needs, without owner and contact details. */
public record AirlineSummary(Long id, String name, String iataCode, String alliance, String logoUrl) {
}
