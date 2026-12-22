package com.aryan.skyroute.common.enums;

/** HELD = reserved for a traveler who is paying; it becomes BOOKED or goes back to AVAILABLE. */
public enum SeatAvailabilityStatus {
    AVAILABLE,
    HELD,
    BOOKED,
    BLOCKED
}
