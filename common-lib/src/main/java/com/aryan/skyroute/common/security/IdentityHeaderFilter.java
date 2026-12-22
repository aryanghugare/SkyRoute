package com.aryan.skyroute.common.security;

import com.aryan.skyroute.common.enums.UserRole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Logs the caller in from the gateway's identity headers. Missing or invalid headers = anonymous. */
public class IdentityHeaderFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        CurrentUser user = readUser(request);
        if (user != null) {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    user, null, List.of(new SimpleGrantedAuthority(user.role().name()))));
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }

    private static CurrentUser readUser(HttpServletRequest request) {
        String id = request.getHeader(IdentityHeaders.USER_ID);
        String role = request.getHeader(IdentityHeaders.USER_ROLE);
        if (id == null || role == null) {
            return null;
        }
        try {
            return new CurrentUser(Long.valueOf(id), request.getHeader(IdentityHeaders.USER_EMAIL),
                    UserRole.valueOf(role));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
