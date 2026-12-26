package com.aryan.skyroute.ancillary.service;

import com.aryan.skyroute.ancillary.dto.FlightMealRequest;
import com.aryan.skyroute.ancillary.model.FlightMeal;
import com.aryan.skyroute.ancillary.model.Meal;
import com.aryan.skyroute.ancillary.repository.FlightMealRepository;
import com.aryan.skyroute.common.dto.FlightMealResponse;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Calls to other services happen before a transaction starts, so no database connection waits for them. */
@Service
@RequiredArgsConstructor
public class FlightMealService {

    private final FlightMealRepository flightMeals;
    private final MealService meals;
    private final OwnAirline ownAirline;
    private final TransactionTemplate transaction;

    /** What a traveler can order on this flight. */
    public List<FlightMealResponse> listOnSale(Long flightId) {
        return sorted(flightMeals.findByFlightId(flightId)).filter(FlightMeal::isOnSale)
                .map(FlightMealService::toResponse).toList();
    }

    /** Also those that are not on sale. */
    public List<FlightMealResponse> listOwn(CurrentUser user, Long flightId) {
        ownAirline.flight(ownAirline.id(user), flightId);
        return sorted(flightMeals.findByFlightId(flightId)).map(FlightMealService::toResponse).toList();
    }

    /** For other services. Unknown ids are left out. */
    public List<FlightMealResponse> getAll(Collection<Long> ids) {
        return flightMeals.findByIdIn(ids).stream().map(FlightMealService::toResponse).toList();
    }

    public FlightMealResponse create(CurrentUser user, FlightMealRequest request) {
        return createAll(user, List.of(request)).getFirst();
    }

    /** All of them or none. */
    public List<FlightMealResponse> createAll(CurrentUser user, List<FlightMealRequest> requests) {
        Long airlineId = ownAirline.id(user);
        requests.stream().map(FlightMealRequest::flightId).distinct().forEach(id -> ownAirline.flight(airlineId, id));
        List<FlightMeal> created = requests.stream().map(request -> {
            FlightMeal flightMeal = new FlightMeal();
            flightMeal.setFlightId(request.flightId());
            flightMeal.setMeal(meals.findOwn(airlineId, request.mealId()));
            return apply(flightMeal, request);
        }).toList();
        try {
            transaction.executeWithoutResult(tx -> flightMeals.saveAllAndFlush(created));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This flight already offers "
                    + (created.size() == 1 ? created.getFirst().getMeal().getName() : "one of these meals"));
        }
        return created.stream().map(FlightMealService::toResponse).toList();
    }

    /** Price and availability; bookings keep the price they were made with. */
    public FlightMealResponse update(CurrentUser user, Long id, FlightMealRequest request) {
        FlightMeal flightMeal = findOwn(user, id);
        if (!flightMeal.getFlightId().equals(request.flightId())
                || !flightMeal.getMeal().getId().equals(request.mealId())) {
            throw new BadRequestException("Flight and meal cannot change; add the other meal instead");
        }
        flightMeals.save(apply(flightMeal, request));
        return toResponse(flightMeal);
    }

    public void delete(CurrentUser user, Long id) {
        flightMeals.delete(findOwn(user, id));
    }

    private FlightMeal findOwn(CurrentUser user, Long id) {
        Long airlineId = ownAirline.id(user);
        return flightMeals.findById(id).filter(m -> m.getMeal().getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Flight meal not found with id " + id));
    }

    private static FlightMeal apply(FlightMeal flightMeal, FlightMealRequest request) {
        flightMeal.setPrice(request.price());
        flightMeal.setAvailable(request.available());
        return flightMeal;
    }

    private static Stream<FlightMeal> sorted(List<FlightMeal> flightMeals) {
        return flightMeals.stream().sorted(Comparator.comparing((FlightMeal m) -> m.getMeal().getDisplayOrder())
                .thenComparing(m -> m.getMeal().getName()));
    }

    private static FlightMealResponse toResponse(FlightMeal f) {
        Meal meal = f.getMeal();
        return FlightMealResponse.builder()
                .id(f.getId())
                .flightId(f.getFlightId())
                .mealId(meal.getId())
                .code(meal.getCode())
                .name(meal.getName())
                .mealType(meal.getMealType())
                .dietaryInfo(meal.getDietaryInfo())
                .ingredients(meal.getIngredients())
                .imageUrl(meal.getImageUrl())
                .requiresAdvanceBooking(meal.getAdvanceBookingHours() != null)
                .advanceBookingHours(meal.getAdvanceBookingHours())
                .price(f.getPrice())
                .available(f.isOnSale())
                .build();
    }
}
