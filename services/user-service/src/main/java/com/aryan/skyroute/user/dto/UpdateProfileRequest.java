package com.aryan.skyroute.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
        @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$", message = "Use the international format, e.g. +919876543210")
        String phone
) {
}
