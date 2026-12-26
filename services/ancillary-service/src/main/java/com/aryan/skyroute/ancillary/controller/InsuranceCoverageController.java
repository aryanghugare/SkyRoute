package com.aryan.skyroute.ancillary.controller;

import com.aryan.skyroute.ancillary.dto.InsuranceCoverageRequest;
import com.aryan.skyroute.ancillary.service.InsuranceCoverageService;
import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.InsuranceCoverageResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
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

/** What the insurances of the caller's airline pay for. Travelers see it with the extras of a flight. */
@RestController
@RequestMapping("/api/insurance-coverages")
@RequiredArgsConstructor
public class InsuranceCoverageController {

    private final InsuranceCoverageService coverages;

    @GetMapping("/ancillary/{ancillaryId}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<InsuranceCoverageResponse>> list(@AuthenticationPrincipal CurrentUser user,
                                                             @PathVariable Long ancillaryId) {
        return ApiResponse.ok(coverages.listOwn(user, ancillaryId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<InsuranceCoverageResponse> create(@AuthenticationPrincipal CurrentUser user,
                                      @Valid @RequestBody InsuranceCoverageRequest request) {
        return ApiResponse.ok("Coverage added", coverages.create(user, request));
    }

    /** All of them or none. */
    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<InsuranceCoverageResponse>> createAll(
            @AuthenticationPrincipal CurrentUser user,
            @RequestBody @Size(min = 1, max = 50) List<@Valid InsuranceCoverageRequest> requests) {
        return ApiResponse.ok(coverages.createAll(user, requests));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<InsuranceCoverageResponse> update(
            @AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
            @Valid @RequestBody InsuranceCoverageRequest request) {
        return ApiResponse.ok("Coverage updated", coverages.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        coverages.delete(user, id);
    }
}
