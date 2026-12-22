package com.aryan.skyroute.common.security;

import com.aryan.skyroute.common.enums.UserRole;

/** The caller, as verified by the gateway. In a controller: @AuthenticationPrincipal CurrentUser user. */
public record CurrentUser(Long id, String email, UserRole role) {
}
