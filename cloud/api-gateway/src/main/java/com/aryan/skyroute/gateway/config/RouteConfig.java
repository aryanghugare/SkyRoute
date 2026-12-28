package com.aryan.skyroute.gateway.config;

import com.aryan.skyroute.gateway.security.AuthFilters;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicate;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerResponse;

import java.net.URI;
import java.util.Arrays;
import java.util.List;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.setPath;
import static org.springframework.cloud.gateway.server.mvc.filter.CircuitBreakerFilterFunctions.circuitBreaker;
import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.web.servlet.function.RequestPredicates.GET;
import static org.springframework.web.servlet.function.RequestPredicates.POST;
import static org.springframework.web.servlet.function.RequestPredicates.path;

/**
 * Which path goes to which service, and who may call it. The first matching route wins, so
 * specific routes come before general ones. Paths not listed here (such as /internal/**) are a 404.
 *
 * <p>The gateway only makes the coarse decision (public, logged in, system admin). Rules that need
 * data, such as "is this your airline?", are checked by the service itself.
 */
@Configuration
public class RouteConfig {

    enum Access { PUBLIC, AUTHENTICATED, ADMIN }

    /** Services that have an API for the outside; notification-service has none. */
    private static final List<String> DOCUMENTED = List.of("user-service", "location-service",
            "airline-core-service", "flight-ops-service", "seat-service", "pricing-service", "ancillary-service",
            "booking-service", "payment-service");

    private final AuthFilters auth;

    public RouteConfig(AuthFilters auth) {
        this.auth = auth;
    }

    @Bean
    public RouterFunction<ServerResponse> routes() {
        // Not /auth/**: the gateway answers /auth/logout itself (LogoutController).
        return serviceRoute("auth", "user-service", Access.PUBLIC,
                POST("/auth/signup").or(POST("/auth/login")))
                .and(serviceRoute("users", "user-service", Access.AUTHENTICATED, path("/api/users/**")))

                // Anyone can look up airports and search flights; only system admins edit locations.
                .and(serviceRoute("locations-read", "location-service", Access.PUBLIC,
                        GET("/api/cities/**").or(GET("/api/airports/**"))))
                .and(serviceRoute("locations-admin", "location-service", Access.ADMIN,
                        paths("/api/cities/**", "/api/airports/**")))
                .and(serviceRoute("flight-search", "flight-ops-service", Access.PUBLIC, GET("/api/flights/search")))
                .and(serviceRoute("airline-filter", "airline-core-service", Access.PUBLIC,
                        GET("/api/airlines/dropdown")))

                .and(serviceRoute("airline-core", "airline-core-service", Access.AUTHENTICATED,
                        paths("/api/airlines/**", "/api/aircrafts/**")))
                .and(serviceRoute("flight-ops", "flight-ops-service", Access.AUTHENTICATED,
                        paths("/api/flights/**", "/api/flight-schedules/**", "/api/flight-instances/**")))
                .and(serviceRoute("seats", "seat-service", Access.AUTHENTICATED,
                        paths("/api/cabin-classes/**", "/api/seat-maps/**", "/api/seats/**",
                                "/api/seat-instances/**")))
                .and(serviceRoute("pricing", "pricing-service", Access.AUTHENTICATED,
                        paths("/api/fares/**", "/api/fare-rules/**", "/api/baggage-policies/**")))
                .and(serviceRoute("ancillaries", "ancillary-service", Access.AUTHENTICATED,
                        paths("/api/ancillaries/**", "/api/meals/**", "/api/flight-meals/**",
                                "/api/insurance-coverages/**", "/api/flight-cabin-ancillaries/**")))
                .and(serviceRoute("bookings", "booking-service", Access.AUTHENTICATED,
                        paths("/api/bookings/**", "/api/tickets/**")))
                .and(serviceRoute("payments", "payment-service", Access.AUTHENTICATED, path("/api/payments/**")));
    }

    /** /docs/booking-service returns the API description of booking-service, for the Swagger page. */
    @Bean
    public RouterFunction<ServerResponse> docs() {
        return DOCUMENTED.stream()
                .map(service -> route("docs-" + service)
                        .route(GET("/docs/" + service), http())
                        .before(auth::stripIdentityHeaders)
                        .before(setPath("/v3/api-docs"))
                        .filter(circuitBreaker(service, URI.create("forward:/fallback")))
                        .filter(lb(service))
                        .build())
                .reduce(RouterFunction::and).orElseThrow();
    }

    private RouterFunction<ServerResponse> serviceRoute(String id, String service, Access access,
                                                        RequestPredicate predicate) {
        // Filters run in the order they are added.
        RouterFunctions.Builder builder = route(id)
                .route(predicate, http())
                .before(auth::stripIdentityHeaders);
        if (access != Access.PUBLIC) {
            builder.before(auth::authenticate);
        }
        if (access == Access.ADMIN) {
            builder.before(auth::requireSystemAdmin);
        }
        // Inside the auth filters, so rejected requests (401, 403) never count as service failures.
        return builder
                .filter(circuitBreaker(service, URI.create("forward:/fallback")))
                .filter(lb(service))
                .build();
    }

    private static RequestPredicate paths(String... patterns) {
        return Arrays.stream(patterns).map(p -> (RequestPredicate) path(p)).reduce(RequestPredicate::or).orElseThrow();
    }
}
