package com.aryan.skyroute.booking.model;

/** REFUND_DUE = the money arrived but the booking could not be kept, so the traveler gets it back. */
public enum AuditAction {
    CREATED,
    CONFIRMED,
    PAYMENT_FAILED,
    EXPIRED,
    CANCELLED,
    REFUND_DUE,
    TICKET_USED
}
