package com.aryan.skyroute.notification.service;

import com.aryan.skyroute.common.dto.BaggagePolicyResponse;
import com.aryan.skyroute.common.dto.FareBenefits;
import com.aryan.skyroute.common.event.BookedPassenger;
import com.aryan.skyroute.common.event.BookingConfirmedEvent;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** The parts of the mail that need more than copying a value. Times are local to the airport. */
public record ConfirmationText(BookingConfirmedEvent booking) {

    private static final Locale LOCALE = Locale.of("en", "IN");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", LOCALE);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", LOCALE);

    public String time(LocalDateTime at) {
        return at.format(TIME);
    }

    public String date(LocalDateTime at) {
        return at.format(DATE);
    }

    public String money(BigDecimal amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(LOCALE);
        format.setCurrency(Currency.getInstance(booking.currency()));
        return format.format(amount);
    }

    /** For example "Sky SR101, Economy, A320, 2 h 15 min". Aircraft and duration only if known. */
    public String flight() {
        String cabin = booking.cabinClass().name().replace('_', ' ').toLowerCase(LOCALE);
        String text = booking.airlineName() + " " + booking.flightNumber() + ", "
                + Character.toUpperCase(cabin.charAt(0)) + cabin.substring(1);
        if (booking.aircraftModel() != null) {
            text += ", " + booking.aircraftModel();
        }
        Integer minutes = booking.durationMinutes();
        return minutes == null ? text : text + ", " + minutes / 60 + " h " + minutes % 60 + " min";
    }

    /** Terminal and gate, as far as they are known. */
    public String gate() {
        String terminal = booking.departureTerminal() == null ? "" : "Terminal " + booking.departureTerminal();
        String gate = booking.departureGate() == null ? "" : "Gate " + booking.departureGate();
        return terminal.isEmpty() || gate.isEmpty() ? terminal + gate : terminal + ", " + gate;
    }

    /** One line per kind of bag; empty if the fare has no baggage policy. */
    public List<String> baggage() {
        BaggagePolicyResponse policy = booking.baggagePolicy();
        if (policy == null) {
            return List.of();
        }
        return List.of("Cabin: " + bags(policy.cabinPieces(), policy.cabinWeightPerPiece()),
                "Check-in: " + bags(policy.checkInPieces(), policy.checkInWeightPerPiece()));
    }

    private static String bags(Integer pieces, BigDecimal weight) {
        if (pieces == null || pieces == 0) {
            return "not included";
        }
        return pieces + (pieces == 1 ? " bag" : " bags")
                + (weight == null ? "" : ", " + weight.stripTrailingZeros().toPlainString() + " kg each");
    }

    public List<String> benefits() {
        FareBenefits b = booking.benefits();
        if (b == null) {
            return List.of();
        }
        Map<String, Boolean> all = new LinkedHashMap<>();
        all.put("Full refund", b.fullRefund());
        all.put("Partial refund", b.partialRefund() && !b.fullRefund());
        all.put("Free date change", b.freeDateChange());
        all.put("Meals included", b.complimentaryMeals());
        all.put("Premium meal choice", b.premiumMealChoice());
        all.put("Drinks included", b.complimentaryBeverages());
        all.put("Extra seat space", b.extraSeatSpace());
        all.put("Preferred seat choice", b.preferredSeatChoice());
        all.put("Advance seat selection", b.advanceSeatSelection());
        all.put("Seats together", b.guaranteedSeatTogether());
        all.put("Priority check-in", b.priorityCheckin());
        all.put("Priority boarding", b.priorityBoarding());
        all.put("Fast-track security", b.fastTrackSecurity());
        all.put("Lounge access", b.loungeAccess());
        all.put("Wi-Fi on board", b.inFlightInternet());
        all.put("Entertainment on board", b.inFlightEntertainment());
        all.put("Airport transfer", b.airportTransfer());
        return all.entrySet().stream().filter(Map.Entry::getValue).map(Map.Entry::getKey).toList();
    }

    /** For mail programs that do not show HTML. */
    static String plain(BookingConfirmedEvent b) {
        ConfirmationText text = new ConfirmationText(b);
        String travelers = b.passengers().stream().map(ConfirmationText::line).collect(Collectors.joining("\n"));
        return """
                Hello %s,

                your booking %s is confirmed.

                %s %s
                %s (%s) %s, %s
                %s (%s) %s, %s

                %s

                Paid: %s (Razorpay payment %s)

                Have a good flight!
                SkyRoute
                """.formatted(b.contactName(), b.bookingReference(), b.airlineName(), b.flightNumber(),
                b.departureCity(), b.departureAirportCode(), text.date(b.departureTime()), text.time(b.departureTime()),
                b.arrivalCity(), b.arrivalAirportCode(), text.date(b.arrivalTime()), text.time(b.arrivalTime()),
                travelers, text.money(b.totalAmount()), b.razorpayPaymentId());
    }

    private static String line(BookedPassenger p) {
        return p.fullName() + ", seat " + p.seatNumber() + ", ticket " + p.ticketNumber();
    }
}
