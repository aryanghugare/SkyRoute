package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.client.AirlineClient;
import com.aryan.skyroute.booking.client.AncillaryClient;
import com.aryan.skyroute.booking.client.FlightClient;
import com.aryan.skyroute.booking.client.PaymentClient;
import com.aryan.skyroute.booking.client.PricingClient;
import com.aryan.skyroute.booking.client.SeatClient;
import com.aryan.skyroute.booking.config.BookingSettings;
import com.aryan.skyroute.booking.dto.BookingRequest;
import com.aryan.skyroute.booking.dto.BookingResponse;
import com.aryan.skyroute.booking.dto.PassengerRequest;
import com.aryan.skyroute.booking.model.Booking;
import com.aryan.skyroute.booking.model.Passenger;
import com.aryan.skyroute.booking.repository.BookingRepository;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.AirportResponse;
import com.aryan.skyroute.common.dto.CityResponse;
import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.dto.FlightCabinAncillaryResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.FlightMealResponse;
import com.aryan.skyroute.common.dto.SeatInstanceResponse;
import com.aryan.skyroute.common.enums.AirlineStatus;
import com.aryan.skyroute.common.enums.BookingStatus;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.FlightStatus;
import com.aryan.skyroute.common.enums.Gender;
import com.aryan.skyroute.common.enums.SeatAvailabilityStatus;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingServiceTest {

    private static final CurrentUser TRAVELER = new CurrentUser(20L, "t@example.com", UserRole.ROLE_CUSTOMER);
    private static final ZoneId DELHI = ZoneId.of("Asia/Kolkata");

    private final BookingRepository repository = mock(BookingRepository.class);
    private final FlightClient flights = mock(FlightClient.class);
    private final PricingClient pricing = mock(PricingClient.class);
    private final SeatClient seats = mock(SeatClient.class);
    private final AncillaryClient ancillaries = mock(AncillaryClient.class);
    private final PaymentClient payments = mock(PaymentClient.class);
    private final BookingService service = new BookingService(repository,
            new BookingPlanner(flights, pricing, seats, ancillaries), mock(AirlineClient.class), payments,
            new BookingSettings(Duration.ofMinutes(15), DELHI),
            new TransactionTemplate(mock(PlatformTransactionManager.class)));

    @BeforeEach
    void flight5DepartsInTenHoursWithSeats1AAnd1B() {
        departure(FlightStatus.SCHEDULED, 10);
        when(pricing.getFare(1L)).thenReturn(FareResponse.builder().id(1L).name("Saver").flightId(5L)
                .cabinClass(CabinClassType.ECONOMY).totalPrice(new BigDecimal("4669.20")).currency("INR").build());
        when(seats.getSeats(any())).thenReturn(List.of(
                seat(11L, "1A", "300.50", CabinClassType.ECONOMY, SeatAvailabilityStatus.AVAILABLE),
                seat(12L, "1B", "0", CabinClassType.ECONOMY, SeatAvailabilityStatus.AVAILABLE)));
        when(ancillaries.getMeals(any())).thenReturn(List.of(FlightMealResponse.builder().id(7L).flightId(5L)
                .name("Thali").price(new BigDecimal("350")).available(true).build()));
        when(ancillaries.getExtras(any())).thenReturn(List.of(FlightCabinAncillaryResponse.builder().id(8L)
                .flightId(5L).cabinClass(CabinClassType.ECONOMY).name("Extra 10 kg").price(new BigDecimal("1200"))
                .maxQuantity(3).available(true).build()));
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private void departure(FlightStatus status, int hoursFromNow) {
        AirportResponse airport = AirportResponse.builder().iataCode("DEL").timeZone("Asia/Kolkata")
                .city(CityResponse.builder().name("Delhi").build()).build();
        when(flights.getFlightInstance(9L)).thenReturn(FlightInstanceResponse.builder().id(9L).flightId(5L)
                .flightNumber("SR101").status(status)
                .airline(AirlineResponse.builder().id(3L).name("Sky").status(AirlineStatus.ACTIVE).build())
                .departureAirport(airport).arrivalAirport(airport)
                .departureTime(LocalDateTime.now(DELHI).plusHours(hoursFromNow)).build());
    }

    private static SeatInstanceResponse seat(Long id, String number, String surcharge, CabinClassType cabin,
                                             SeatAvailabilityStatus status) {
        return SeatInstanceResponse.builder().id(id).flightInstanceId(9L).seatNumber(number).cabinClass(cabin)
                .surcharge(new BigDecimal(surcharge)).status(status).build();
    }

    private static PassengerRequest passenger(Long seatId, Long mealId) {
        return new PassengerRequest(" Asha ", "Rao", LocalDate.of(1995, 6, 15), Gender.FEMALE, "in", "m1234567",
                false, seatId, mealId);
    }

    private static BookingRequest request(int bags, String expectedTotal, PassengerRequest... passengers) {
        return new BookingRequest(9L, 1L, List.of(passengers),
                bags == 0 ? null : List.of(new BookingRequest.ExtraRequest(8L, bags)),
                new BookingRequest.ContactRequest("Asha Rao", "asha@example.com", "+919876543210"),
                expectedTotal == null ? null : new BigDecimal(expectedTotal));
    }

    private Booking saved(BookingStatus status) {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setUserId(20L);
        booking.setStatus(status);
        Passenger passenger = new Passenger();
        passenger.setFirstName("Asha");
        passenger.setLastName("Rao");
        booking.addPassenger(passenger);
        when(repository.findWithPassengersById(1L)).thenReturn(Optional.of(booking));
        return booking;
    }

    @Test
    void totalIsFarePerPassengerPlusSeatsMealsAndExtras() {
        BookingResponse booking = service.create(TRAVELER, request(2, null, passenger(11L, 7L), passenger(12L, 7L)));

        assertThat(booking.fareTotal()).isEqualByComparingTo("9338.40");
        assertThat(booking.seatTotal()).isEqualByComparingTo("300.50");
        assertThat(booking.addOnTotal()).isEqualByComparingTo("3100");
        assertThat(booking.totalAmount()).isEqualByComparingTo("12738.90");
        assertThat(booking.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(booking.reference()).matches("[A-HJ-NP-Z2-9]{6}");
        assertThat(booking.passengers().getFirst().passport()).isEqualTo("*****567");
        assertThat(booking.passengers().getFirst().firstName()).isEqualTo("Asha");
    }

    @Test
    void aPriceThatChangedSinceItWasShownIsRefused() {
        assertThat(service.create(TRAVELER, request(0, "4669.2", passenger(12L, null))).totalAmount())
                .isEqualByComparingTo("4669.20");
        assertThatThrownBy(() -> service.create(TRAVELER, request(0, "4000", passenger(12L, null))))
                .isInstanceOf(ConflictException.class).hasMessageContaining("4669.20");
    }

    @Test
    void seatsOfAnUnpaidBookingAreKept() {
        when(repository.findTakenSeats(any(), any())).thenReturn(List.of("1A"));

        assertThatThrownBy(() -> service.create(TRAVELER, request(0, null, passenger(11L, null))))
                .isInstanceOf(ConflictException.class).hasMessageContaining("1A");
        verify(repository, never()).save(any());
    }

    @Test
    void twoPassengersCannotShareASeat() {
        assertThatThrownBy(() -> service.create(TRAVELER, request(0, null, passenger(11L, null), passenger(11L, null))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void seatMustBeFreeAndInTheCabinOfTheFare() {
        when(seats.getSeats(any())).thenReturn(List.of(
                seat(11L, "1A", "0", CabinClassType.BUSINESS, SeatAvailabilityStatus.AVAILABLE),
                seat(12L, "1B", "0", CabinClassType.ECONOMY, SeatAvailabilityStatus.BOOKED)));

        assertThatThrownBy(() -> service.create(TRAVELER, request(0, null, passenger(11L, null))))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.create(TRAVELER, request(0, null, passenger(12L, null))))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.create(TRAVELER, request(0, null, passenger(99L, null))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void cancelledAndDepartedFlightsCannotBeBooked() {
        departure(FlightStatus.CANCELLED, 10);
        assertThatThrownBy(() -> service.create(TRAVELER, request(0, null, passenger(11L, null))))
                .isInstanceOf(ConflictException.class).hasMessageContaining("CANCELLED");
        departure(FlightStatus.SCHEDULED, -1);
        assertThatThrownBy(() -> service.create(TRAVELER, request(0, null, passenger(11L, null))))
                .isInstanceOf(ConflictException.class).hasMessageContaining("departed");
    }

    @Test
    void aMealWithNoticeCannotBeOrderedTooLate() {
        when(ancillaries.getMeals(any())).thenReturn(List.of(FlightMealResponse.builder().id(7L).flightId(5L)
                .name("Thali").price(BigDecimal.TEN).available(true).advanceBookingHours(24).build()));

        assertThatThrownBy(() -> service.create(TRAVELER, request(0, null, passenger(11L, 7L))))
                .isInstanceOf(ConflictException.class).hasMessageContaining("24 hours");
    }

    @Test
    void moreExtrasThanAllowedAreRefused() {
        assertThatThrownBy(() -> service.create(TRAVELER, request(4, null, passenger(11L, null))))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("At most 3");
    }

    @Test
    void onlyAnUnpaidBookingThatHasNotExpiredCanBePaid() {
        Booking booking = saved(BookingStatus.PENDING);
        when(repository.findById(1L)).thenReturn(Optional.of(booking));
        booking.setTotalAmount(new BigDecimal("4669.20"));
        booking.setExpiresAt(Instant.now().plusSeconds(60));
        service.startPayment(TRAVELER, 1L);
        verify(payments).initiate(any());

        booking.setExpiresAt(Instant.now().minusSeconds(1));
        assertThatThrownBy(() -> service.startPayment(TRAVELER, 1L)).isInstanceOf(ConflictException.class);
        booking.setStatus(BookingStatus.CONFIRMED);
        assertThatThrownBy(() -> service.startPayment(TRAVELER, 1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void confirmingTwiceKeepsTheSameTickets() {
        saved(BookingStatus.PENDING);

        String ticket = service.confirm(1L, "pay_1").passengers().getFirst().ticketNumber();

        assertThat(ticket).matches("[0-9]{13}");
        assertThat(service.confirm(1L, "pay_1").passengers().getFirst().ticketNumber()).isEqualTo(ticket);
        assertThatThrownBy(() -> service.confirm(1L, "pay_2")).isInstanceOf(ConflictException.class);
    }

    @Test
    void onlyTheOwnerCanCancelAndOnlyBeforePaying() {
        Booking booking = saved(BookingStatus.PENDING);
        CurrentUser stranger = new CurrentUser(21L, "x@example.com", UserRole.ROLE_CUSTOMER);

        assertThatThrownBy(() -> service.cancel(stranger, 1L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.get(stranger, 1L)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(service.cancel(TRAVELER, 1L).status()).isEqualTo(BookingStatus.CANCELLED);
        booking.setStatus(BookingStatus.CONFIRMED);
        assertThatThrownBy(() -> service.cancel(TRAVELER, 1L)).isInstanceOf(ConflictException.class);
    }
}
