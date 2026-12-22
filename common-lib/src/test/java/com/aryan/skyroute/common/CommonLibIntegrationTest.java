package com.aryan.skyroute.common;

import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.common.security.IdentityHeaders;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Boots a tiny service that only depends on common-lib and checks security and error format over HTTP. */
@SpringBootTest(properties = {
        "skyroute.security.public-paths=/auth/**",
        "skyroute.security.public-get-paths=/api/airports/**"})
class CommonLibIntegrationTest {

    record CreateFlight(@NotBlank(message = "flight number is required") String flightNumber) {
    }

    @SpringBootApplication
    static class TestService {

        @RestController
        static class TestController {
            @GetMapping("/api/me")
            CurrentUser me(@AuthenticationPrincipal CurrentUser user) {
                return user;
            }

            @GetMapping("/api/airports/{id}")
            String airport(@PathVariable Long id) {
                throw new ResourceNotFoundException("Airport not found with id " + id);
            }

            @PostMapping("/api/airports/{id}")
            String editAirport(@PathVariable Long id) {
                return "ok";
            }

            @PostMapping("/auth/login")
            String login() {
                return "ok";
            }

            @PreAuthorize("hasRole('AIRLINE_OWNER')")
            @PostMapping("/api/flights")
            String create(@Valid @RequestBody CreateFlight request) {
                return "ok";
            }

            @GetMapping("/api/seat")
            String seat() {
                throw new ConflictException("Seat 12A is already booked");
            }

            @GetMapping("/api/boom")
            String boom() {
                throw new IllegalStateException("db password is hunter2");
            }
        }
    }

    @Autowired
    private WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static MockHttpServletRequestBuilder as(String role, MockHttpServletRequestBuilder request) {
        return request.header(IdentityHeaders.USER_ID, "42")
                .header(IdentityHeaders.USER_EMAIL, "a@example.com")
                .header(IdentityHeaders.USER_ROLE, role);
    }

    private static MockHttpServletRequestBuilder createFlight(String json) {
        return post("/api/flights").contentType(MediaType.APPLICATION_JSON).content(json);
    }

    @Test
    void identityHeadersBecomeTheCurrentUser() throws Exception {
        mvc.perform(as("ROLE_CUSTOMER", get("/api/me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.role").value("ROLE_CUSTOMER"));
    }

    @Test
    void anonymousAndUnknownRolesGet401InTheStandardFormat() throws Exception {
        mvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/me"));
        mvc.perform(as("ROLE_HACKER", get("/api/me"))).andExpect(status().isUnauthorized());
    }

    @Test
    void preAuthorizeAnswers403ForTheWrongRole() throws Exception {
        String body = "{\"flightNumber\":\"SR101\"}";
        mvc.perform(as("ROLE_CUSTOMER", createFlight(body)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(as("ROLE_AIRLINE_OWNER", createFlight(body))).andExpect(status().isOk());
    }

    @Test
    void publicGetPathsAreReadOnlyForAnonymousUsers() throws Exception {
        mvc.perform(get("/api/airports/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Airport not found with id 9"));
        mvc.perform(post("/api/airports/9")).andExpect(status().isUnauthorized());
        mvc.perform(post("/auth/login")).andExpect(status().isOk());
    }

    @Test
    void validationErrorsNameTheField() throws Exception {
        mvc.perform(as("ROLE_AIRLINE_OWNER", createFlight("{\"flightNumber\":\"\"}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.flightNumber").value("flight number is required"));
        mvc.perform(as("ROLE_AIRLINE_OWNER", createFlight("{not json")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    void errorsKeepTheirStatusAndNeverLeakDetails() throws Exception {
        mvc.perform(as("ROLE_CUSTOMER", get("/api/seat"))).andExpect(status().isConflict());
        mvc.perform(as("ROLE_CUSTOMER", get("/api/unknown"))).andExpect(status().isNotFound());
        mvc.perform(as("ROLE_CUSTOMER", post("/api/seat"))).andExpect(status().isMethodNotAllowed());
        mvc.perform(get("/api/airports/abc")).andExpect(status().isBadRequest());
        mvc.perform(as("ROLE_CUSTOMER", get("/api/boom")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong"));
    }
}
