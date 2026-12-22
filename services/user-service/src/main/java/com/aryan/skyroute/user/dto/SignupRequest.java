package com.aryan.skyroute.user.dto;

import com.aryan.skyroute.common.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 255) String email,
        @NotNull(message = "Password is required")
        @Size(min = 8, message = "Password must have at least 8 characters") String password,
        @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$", message = "Use the international format, e.g. +919876543210")
        String phone,
        @NotNull(message = "Role is required") UserRole role
) {

    /** Keeps the password out of logs. */
    @Override
    public String toString() {
        return "SignupRequest[email=" + email + ", role=" + role + "]";
    }
}
