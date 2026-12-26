package com.aryan.skyroute.booking.dto;

import com.aryan.skyroute.common.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Locale;

/** flightMealId is optional. nationality is a country code, e.g. IN. */
public record PassengerRequest(
        @NotBlank(message = "First name is required") @Size(max = 50) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 50) String lastName,
        @NotNull(message = "Date of birth is required") @Past LocalDate dateOfBirth,
        @NotNull(message = "Gender is required") Gender gender,
        @Pattern(regexp = "[A-Z]{2}", message = "Nationality is a two-letter country code") String nationality,
        @Pattern(regexp = "[A-Z0-9]{6,20}", message = "Passport number is not valid") String passportNumber,
        boolean wheelchair,
        @NotNull(message = "Choose a seat") Long seatInstanceId,
        Long flightMealId
) {
    public PassengerRequest {
        firstName = firstName == null ? null : firstName.trim();
        lastName = lastName == null ? null : lastName.trim();
        nationality = nationality == null ? null : nationality.trim().toUpperCase(Locale.ROOT);
        passportNumber = passportNumber == null ? null : passportNumber.trim().toUpperCase(Locale.ROOT);
    }
}
