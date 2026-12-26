package com.aryan.skyroute.ancillary.controller;

import com.aryan.skyroute.ancillary.dto.AncillaryRequest;
import com.aryan.skyroute.ancillary.dto.AncillaryResponse;
import com.aryan.skyroute.ancillary.service.AncillaryService;
import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.security.CurrentUser;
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

/** The extras catalogue of the caller's airline. */
@RestController
@RequestMapping("/api/ancillaries")
@RequiredArgsConstructor
public class AncillaryController {

    private final AncillaryService ancillaries;

    @GetMapping
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<AncillaryResponse>> list(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(ancillaries.listOwn(user));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<AncillaryResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(ancillaries.getOwn(user, id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<AncillaryResponse> create(@AuthenticationPrincipal CurrentUser user,
                                      @Valid @RequestBody AncillaryRequest request) {
        return ApiResponse.ok("Extra added", ancillaries.create(user, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<AncillaryResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                      @Valid @RequestBody AncillaryRequest request) {
        return ApiResponse.ok("Extra updated", ancillaries.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        ancillaries.delete(user, id);
    }
}
