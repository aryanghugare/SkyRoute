package com.aryan.skyroute.ancillary.service;

import com.aryan.skyroute.ancillary.dto.MealRequest;
import com.aryan.skyroute.ancillary.dto.MealResponse;
import com.aryan.skyroute.ancillary.model.Meal;
import com.aryan.skyroute.ancillary.repository.FlightMealRepository;
import com.aryan.skyroute.ancillary.repository.MealRepository;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MealService {

    private final MealRepository meals;
    private final FlightMealRepository flightMeals;
    private final OwnAirline ownAirline;

    public List<MealResponse> listOwn(CurrentUser user) {
        return meals.findByAirlineIdOrderByDisplayOrderAscNameAsc(ownAirline.id(user)).stream()
                .map(MealService::toResponse).toList();
    }

    public MealResponse getOwn(CurrentUser user, Long id) {
        return toResponse(findOwn(ownAirline.id(user), id));
    }

    public MealResponse create(CurrentUser user, MealRequest request) {
        Meal created = new Meal();
        created.setAirlineId(ownAirline.id(user));
        return save(created, request);
    }

    public MealResponse update(CurrentUser user, Long id, MealRequest request) {
        return save(findOwn(ownAirline.id(user), id), request);
    }

    public void delete(CurrentUser user, Long id) {
        Meal meal = findOwn(ownAirline.id(user), id);
        if (flightMeals.existsByMealId(id)) {
            throw new ConflictException("Flights still offer " + meal.getName()
                    + "; take it off those flights first, or mark it as unavailable");
        }
        meals.delete(meal);
    }

    /** Another airline's meal looks like it does not exist. */
    Meal findOwn(Long airlineId, Long id) {
        return meals.findById(id).filter(x -> x.getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Meal not found with id " + id));
    }

    private MealResponse save(Meal target, MealRequest request) {
        target.setCode(request.code());
        target.setName(request.name());
        target.setMealType(request.mealType());
        target.setDietaryInfo(request.dietaryInfo());
        target.setIngredients(request.ingredients());
        target.setImageUrl(request.imageUrl());
        target.setAvailable(request.available());
        target.setAdvanceBookingHours(request.advanceBookingHours());
        target.setDisplayOrder(request.displayOrder());
        try {
            return toResponse(meals.save(target));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("You already have a meal with code " + request.code());
        }
    }

    private static MealResponse toResponse(Meal x) {
        return MealResponse.builder()
                .id(x.getId())
                .code(x.getCode())
                .name(x.getName())
                .mealType(x.getMealType())
                .dietaryInfo(x.getDietaryInfo())
                .ingredients(x.getIngredients())
                .imageUrl(x.getImageUrl())
                .available(x.isAvailable())
                .advanceBookingHours(x.getAdvanceBookingHours())
                .displayOrder(x.getDisplayOrder())
                .build();
    }
}
