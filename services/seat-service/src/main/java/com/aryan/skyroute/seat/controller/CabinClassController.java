package com.aryan.skyroute.seat.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.CabinClassResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.seat.dto.CabinClassRequest;
import com.aryan.skyroute.seat.service.CabinClassService;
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

@RestController
@RequestMapping("/api/cabin-classes")
@PreAuthorize("hasRole('AIRLINE_OWNER')")
@RequiredArgsConstructor
public class CabinClassController {

    private final CabinClassService cabins;

    @GetMapping("/aircraft/{aircraftId}")
    public ApiResponse<List<CabinClassResponse>> list(@AuthenticationPrincipal CurrentUser user, @PathVariable Long aircraftId) {
        return ApiResponse.ok(cabins.listOwn(user, aircraftId));
    }

    @GetMapping("/{id}")
    public ApiResponse<CabinClassResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(cabins.getOwn(user, id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CabinClassResponse> create(@AuthenticationPrincipal CurrentUser user,
                                                  @Valid @RequestBody CabinClassRequest request) {
        return ApiResponse.ok("Cabin added", cabins.create(user, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<CabinClassResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                                  @Valid @RequestBody CabinClassRequest request) {
        return ApiResponse.ok("Cabin updated", cabins.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        cabins.delete(user, id);
    }
}
