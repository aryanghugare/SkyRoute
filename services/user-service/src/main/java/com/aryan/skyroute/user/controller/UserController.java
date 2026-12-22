package com.aryan.skyroute.user.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.dto.UserResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.user.dto.UpdateProfileRequest;
import com.aryan.skyroute.user.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService users;

    @GetMapping("/api/users/profile")
    public ApiResponse<UserResponse> profile(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(users.get(user.id()));
    }

    @PutMapping("/api/users/profile")
    public ApiResponse<UserResponse> updateProfile(@AuthenticationPrincipal CurrentUser user,
                                                   @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok("Profile updated", users.updateProfile(user.id(), request));
    }

    @GetMapping("/api/users")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<PageResponse<UserResponse>> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                                        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(users.list(page, size));
    }

    @GetMapping("/api/users/{id}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<UserResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(users.get(id));
    }

    /** For other services through Feign; the gateway has no route here. */
    @GetMapping("/internal/users/{id}")
    public UserResponse internalGet(@PathVariable Long id) {
        return users.get(id);
    }
}
