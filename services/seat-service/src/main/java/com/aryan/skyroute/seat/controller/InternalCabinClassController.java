package com.aryan.skyroute.seat.controller;

import com.aryan.skyroute.common.dto.CabinClassResponse;
import com.aryan.skyroute.seat.service.CabinClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** For other services through Feign; the gateway has no route here. */
@RestController
@RequestMapping("/internal/cabin-classes")
@RequiredArgsConstructor
public class InternalCabinClassController {

    private final CabinClassService cabins;

    @GetMapping("/{id}")
    public CabinClassResponse get(@PathVariable Long id) {
        return cabins.get(id);
    }
}
