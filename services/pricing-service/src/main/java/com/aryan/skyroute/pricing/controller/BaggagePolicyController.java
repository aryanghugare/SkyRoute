package com.aryan.skyroute.pricing.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.BaggagePolicyResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.pricing.dto.BaggagePolicyRequest;
import com.aryan.skyroute.pricing.service.BaggagePolicyService;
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
@RequestMapping("/api/baggage-policies")
@RequiredArgsConstructor
public class BaggagePolicyController {

    private final BaggagePolicyService baggage;

    @GetMapping("/fare/{fareId}")
    public ApiResponse<BaggagePolicyResponse> getByFare(@PathVariable Long fareId) {
        return ApiResponse.ok(baggage.getByFare(fareId));
    }

    @GetMapping
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<BaggagePolicyResponse>> list(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(baggage.listOwn(user));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<BaggagePolicyResponse> create(@AuthenticationPrincipal CurrentUser user,
                                      @Valid @RequestBody BaggagePolicyRequest request) {
        return ApiResponse.ok("Baggage policy added", baggage.create(user, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<BaggagePolicyResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                      @Valid @RequestBody BaggagePolicyRequest request) {
        return ApiResponse.ok("Baggage policy updated", baggage.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        baggage.delete(user, id);
    }
}
