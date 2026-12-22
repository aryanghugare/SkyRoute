package com.aryan.skyroute.common.config;

import com.aryan.skyroute.common.exception.ErrorResponse;
import com.aryan.skyroute.common.exception.GlobalExceptionHandler;
import com.aryan.skyroute.common.security.IdentityHeaderFilter;
import com.aryan.skyroute.common.security.SecurityPaths;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

/**
 * Error format and security shared by all services. A service only scans its own package, so this is
 * loaded through META-INF/spring/...AutoConfiguration.imports as soon as it depends on common-lib.
 */
@AutoConfiguration(beforeName = {
        "org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration",
        "org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration"})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableMethodSecurity
@EnableConfigurationProperties(SecurityPaths.class)
@Import(GlobalExceptionHandler.class)
public class CommonAutoConfiguration {

    /**
     * Everything needs a login unless listed in SecurityPaths. /internal/** is for calls between
     * services: the gateway has no route for it, so it cannot be reached from outside.
     */
    @Bean
    @ConditionalOnMissingBean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityPaths paths, JsonMapper json) {
        return http
                // No cookies or sessions: identity travels in headers, so CSRF does not apply.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new IdentityHeaderFilter(), AuthorizationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/**", "/internal/**", "/error",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(paths.publicPaths().toArray(String[]::new)).permitAll()
                        .requestMatchers(HttpMethod.GET, paths.publicGetPaths().toArray(String[]::new)).permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                write(json, req, res, HttpStatus.UNAUTHORIZED, "Please log in"))
                        .accessDeniedHandler((req, res, ex) ->
                                write(json, req, res, HttpStatus.FORBIDDEN, "You are not allowed to do this")))
                .build();
    }

    /** Services never check passwords themselves; this stops Boot from creating a default user. */
    @Bean
    @ConditionalOnMissingBean
    public UserDetailsService noLocalUsers() {
        return username -> {
            throw new UsernameNotFoundException("Services do not log users in");
        };
    }

    private static void write(JsonMapper json, HttpServletRequest req, HttpServletResponse res,
                              HttpStatus status, String message) throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(res.getOutputStream(), ErrorResponse.of(status, message, req.getRequestURI(), null));
    }
}
