package com.aryan.skyroute.booking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Prices are never taken from the request. expectedTotal is optional: if the app sends the total it
 * showed and a price has changed since, the booking is refused instead of costing more.
 */
public record BookingRequest(
        @NotNull(message = "Choose a departure") Long flightInstanceId,
        @NotNull(message = "Choose a fare") Long fareId,
        @NotNull(message = "Add at least one passenger") @Size(min = 1, max = 9, message = "1 to 9 passengers")
        List<@NotNull @Valid PassengerRequest> passengers,
        @Size(max = 20) List<@NotNull @Valid ExtraRequest> extras,
        @NotNull(message = "Contact is required") @Valid ContactRequest contact,
        @PositiveOrZero BigDecimal expectedTotal
) {
    public BookingRequest {
        extras = extras == null ? List.of() : extras;
    }

    /** id of an extra offered on this flight and cabin. */
    public record ExtraRequest(
            @NotNull(message = "Extra is required") Long flightCabinAncillaryId,
            @NotNull(message = "Quantity is required") @Min(1) @Max(20) Integer quantity
    ) {
    }

    public record ContactRequest(
            @NotBlank(message = "Name is required") @Size(max = 100) String name,
            @NotBlank(message = "Email is required") @Email @Size(max = 150) String email,
            @NotNull(message = "Phone is required")
            @Pattern(regexp = "\\+?[0-9]{8,15}", message = "Phone number is not valid") String phone
    ) {
    }
}
