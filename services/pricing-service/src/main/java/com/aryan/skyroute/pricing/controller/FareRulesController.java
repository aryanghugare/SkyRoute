package com.aryan.skyroute.pricing.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.FareRulesResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.pricing.dto.FareRulesRequest;
import com.aryan.skyroute.pricing.service.FareRulesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Anyone logged in can read them for one fare; the rest is for the airline. */
@RestController
@RequestMapping("/api/fare-rules")
@RequiredArgsConstructor
public class FareRulesController {

    private final FareRulesService fareRules;

    @GetMapping("/fare/{fareId}")
    public ApiResponse<FareRulesResponse> getByFare(@PathVariable Long fareId) {
        return ApiResponse.ok(fareRules.getByFare(fareId));
    }

    @GetMapping
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<FareRulesResponse>> list(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(fareRules.listOwn(user));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FareRulesResponse> create(@AuthenticationPrincipal CurrentUser user,
                                      @Valid @RequestBody FareRulesRequest request) {
        return ApiResponse.ok("Fare rules added", fareRules.create(user, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FareRulesResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                      @Valid @RequestBody FareRulesRequest request) {
        return ApiResponse.ok("Fare rules updated", fareRules.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        fareRules.delete(user, id);
    }
}
