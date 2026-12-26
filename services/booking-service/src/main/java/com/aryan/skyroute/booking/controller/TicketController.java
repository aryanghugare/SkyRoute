package com.aryan.skyroute.booking.controller;

import com.aryan.skyroute.booking.dto.TicketResponse;
import com.aryan.skyroute.booking.service.TicketService;
import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService tickets;

    @GetMapping("/{ticketNumber}")
    public ApiResponse<TicketResponse> get(@AuthenticationPrincipal CurrentUser user,
                                           @PathVariable String ticketNumber) {
        return ApiResponse.ok(tickets.get(user, ticketNumber));
    }

    @PatchMapping("/{ticketNumber}/use")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<TicketResponse> use(@AuthenticationPrincipal CurrentUser user,
                                           @PathVariable String ticketNumber) {
        return ApiResponse.ok("Ticket used", tickets.use(user, ticketNumber));
    }
}
