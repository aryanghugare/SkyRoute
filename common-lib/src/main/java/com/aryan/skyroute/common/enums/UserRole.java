package com.aryan.skyroute.common.enums;

/** Stored on the user, carried in the JWT and used in @PreAuthorize("hasRole(...)"). */
public enum UserRole {
    ROLE_CUSTOMER,
    ROLE_AIRLINE_OWNER,
    ROLE_SYSTEM_ADMIN
}
