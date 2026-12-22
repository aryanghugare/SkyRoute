package com.aryan.skyroute.user.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.user.dto.AuthResponse;
import com.aryan.skyroute.user.dto.LoginRequest;
import com.aryan.skyroute.user.dto.SignupRequest;
import com.aryan.skyroute.user.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Public. Logout is answered by the gateway. */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService auth;

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AuthResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ApiResponse.ok("Welcome to SkyRoute", auth.signup(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Welcome back", auth.login(request));
    }
}
