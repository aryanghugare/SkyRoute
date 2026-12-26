package com.aryan.skyroute.booking.service;

import java.security.SecureRandom;
import java.util.stream.Collectors;

/** References and ticket numbers. Random, so they cannot be guessed from an earlier one. */
final class Codes {

    /** Without 0/O and 1/I, which are easily mixed up on the phone. */
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private Codes() {
    }

    static String bookingReference() {
        return RANDOM.ints(6, 0, LETTERS.length()).mapToObj(i -> String.valueOf(LETTERS.charAt(i)))
                .collect(Collectors.joining());
    }

    /** 13 digits, like the tickets of real airlines. */
    static String ticketNumber() {
        return String.valueOf(RANDOM.nextLong(1_000_000_000_000L, 10_000_000_000_000L));
    }
}
