package com.aryan.skyroute.ancillary.service;

import com.aryan.skyroute.ancillary.client.AirlineClient;
import com.aryan.skyroute.ancillary.client.FlightClient;
import com.aryan.skyroute.ancillary.dto.FlightMealRequest;
import com.aryan.skyroute.ancillary.model.FlightMeal;
import com.aryan.skyroute.ancillary.model.Meal;
import com.aryan.skyroute.ancillary.repository.FlightMealRepository;
import com.aryan.skyroute.ancillary.repository.MealRepository;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.FlightMealResponse;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FlightMealServiceTest {

    private static final CurrentUser OWNER = new CurrentUser(10L, "o@example.com", UserRole.ROLE_AIRLINE_OWNER);

    private final FlightMealRepository repository = mock(FlightMealRepository.class);
    private final MealRepository mealRepository = mock(MealRepository.class);
    private final AirlineClient airlines = mock(AirlineClient.class);
    private final FlightClient flights = mock(FlightClient.class);
    private final OwnAirline ownAirline = new OwnAirline(airlines, flights);
    private final MealService meals = new MealService(mealRepository, repository, ownAirline);
    private final FlightMealService service = new FlightMealService(repository, meals, ownAirline,
            new TransactionTemplate(mock(PlatformTransactionManager.class)));
    private final Meal thali = meal();

    @BeforeEach
    void airline3FliesFlight5AndServesThali() {
        when(airlines.getAirlineByOwner(10L)).thenReturn(AirlineResponse.builder().id(3L).build());
        when(flights.getFlight(5L)).thenReturn(FlightResponse.builder().id(5L).airlineId(3L).build());
        when(flights.getFlight(6L)).thenReturn(FlightResponse.builder().id(6L).airlineId(99L).build());
        when(mealRepository.findById(1L)).thenReturn(Optional.of(thali));
    }

    private static Meal meal() {
        Meal meal = new Meal();
        meal.setId(1L);
        meal.setAirlineId(3L);
        meal.setName("Thali");
        meal.setAvailable(true);
        return meal;
    }

    private FlightMeal offered(boolean available) {
        FlightMeal flightMeal = new FlightMeal();
        flightMeal.setFlightId(5L);
        flightMeal.setMeal(thali);
        flightMeal.setPrice(new BigDecimal("350.50"));
        flightMeal.setAvailable(available);
        return flightMeal;
    }

    private static FlightMealRequest request(Long flightId) {
        return new FlightMealRequest(flightId, 1L, new BigDecimal("350.50"), null);
    }

    @Test
    void addsAMealToOwnFlight() {
        FlightMealResponse meal = service.create(OWNER, request(5L));

        assertThat(meal.name()).isEqualTo("Thali");
        assertThat(meal.price()).isEqualByComparingTo("350.50");
        assertThat(meal.available()).isTrue();
    }

    @Test
    void oneForeignFlightInTheListSavesNothing() {
        assertThatThrownBy(() -> service.createAll(OWNER, List.of(request(5L), request(6L))))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).saveAllAndFlush(any());
    }

    @Test
    void theSameMealTwiceIsAConflict() {
        when(repository.saveAllAndFlush(any())).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() -> service.create(OWNER, request(5L)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Thali");
    }

    @Test
    void travelersOnlySeeMealsOnSale() {
        when(repository.findByFlightId(5L)).thenReturn(List.of(offered(true), offered(false)));
        assertThat(service.listOnSale(5L)).hasSize(1);

        thali.setAvailable(false);
        assertThat(service.listOnSale(5L)).isEmpty();
        assertThat(service.listOwn(OWNER, 5L)).hasSize(2);
    }

    @Test
    void aMealThatFlightsOfferCannotBeDeleted() {
        when(repository.existsByMealId(1L)).thenReturn(true);

        assertThatThrownBy(() -> meals.delete(OWNER, 1L)).isInstanceOf(ConflictException.class);
        verify(mealRepository, never()).delete(any(Meal.class));
    }
}
