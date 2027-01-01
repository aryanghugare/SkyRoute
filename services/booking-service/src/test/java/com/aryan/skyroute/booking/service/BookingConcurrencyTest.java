package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.BookingServiceApplication;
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
import com.aryan.skyroute.booking.repository.BookingRepository;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.AirportResponse;
import com.aryan.skyroute.common.dto.CityResponse;
import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.SeatInstanceResponse;
import com.aryan.skyroute.common.enums.AirlineStatus;
import com.aryan.skyroute.common.enums.BookingStatus;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.FlightStatus;
import com.aryan.skyroute.common.enums.Gender;
import com.aryan.skyroute.common.enums.SeatAvailabilityStatus;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Many travelers want the same seat at the same moment, against a real PostgreSQL. The Redis holds are
 * switched off here on purpose: the database alone has to make sure that a seat is sold once.
 * Skipped on a machine without Docker.
 */
@DataJpaTest(showSql = false, properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        // 499 of 500 requests are refused on purpose: no need to log each of them.
        "logging.level.com.aryan.skyroute.booking.service.BookingService=ERROR"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
// Every request commits by itself, as in the running service; the test has no transaction of its own.
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Testcontainers(disabledWithoutDocker = true)
class BookingConcurrencyTest {

    private static final int REQUESTS = 500;
    private static final ZoneId DELHI = ZoneId.of("Asia/Kolkata");

    @Container
    @ServiceConnection
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    /** Only the entities, the repositories and the audit log; no web layer, Kafka or Feign. */
    @SpringBootConfiguration
    @AutoConfigurationPackage(basePackageClasses = BookingServiceApplication.class)
    @Import(AuditLog.class)
    static class OnlyTheDatabase {
    }

    @Autowired
    private BookingRepository bookings;
    @Autowired
    private AuditLog audit;
    @Autowired
    private PlatformTransactionManager transactions;

    private final FlightClient flights = mock(FlightClient.class);
    private final PricingClient pricing = mock(PricingClient.class);
    private final SeatClient seats = mock(SeatClient.class);
    private BookingService service;

    @BeforeEach
    void everySeatLooksFreeAndNothingIsHeld() {
        AirportResponse airport = AirportResponse.builder().iataCode("DEL").timeZone("Asia/Kolkata")
                .city(CityResponse.builder().name("Delhi").build()).build();
        when(flights.getFlightInstance(anyLong())).thenAnswer(call -> FlightInstanceResponse.builder()
                .id(call.getArgument(0)).flightId(5L).flightNumber("SR101").status(FlightStatus.SCHEDULED)
                .airline(AirlineResponse.builder().id(3L).name("Sky").status(AirlineStatus.ACTIVE).build())
                .departureAirport(airport).arrivalAirport(airport)
                .departureTime(LocalDateTime.now(DELHI).plusHours(10)).build());
        when(pricing.getFare(1L)).thenReturn(FareResponse.builder().id(1L).name("Saver").flightId(5L)
                .cabinClass(CabinClassType.ECONOMY).totalPrice(new BigDecimal("4669.20")).currency("INR").build());
        // What seat-service would say a moment before: the seat is free. Seat 11 of departure 9 has id 911.
        when(seats.getSeats(any())).thenAnswer(call -> call.<Collection<Long>>getArgument(0).stream()
                .map(id -> SeatInstanceResponse.builder().id(id).flightInstanceId(id / 100).seatNumber("S" + id % 100)
                        .cabinClass(CabinClassType.ECONOMY).surcharge(BigDecimal.ZERO)
                        .status(SeatAvailabilityStatus.AVAILABLE).build())
                .toList());
        when(seats.hold(any())).thenReturn(false);
        service = new BookingService(bookings, new BookingPlanner(flights, pricing, seats, mock(AncillaryClient.class)),
                mock(AirlineClient.class), mock(PaymentClient.class), seats,
                new BookingSettings(Duration.ofMinutes(15), DELHI), new TransactionTemplate(transactions), audit,
                mock(ApplicationEventPublisher.class));
    }

    /** Request number i is one traveler who wants these seats of this departure. */
    private BookingResponse book(int i, long departure, List<Integer> seatsWanted) {
        List<PassengerRequest> passengers = seatsWanted.stream().map(seat -> new PassengerRequest("Asha", "Rao",
                LocalDate.of(1995, 6, 15), Gender.FEMALE, "IN", "M1234567", false, departure * 100 + seat, null))
                .toList();
        CurrentUser traveler = new CurrentUser(1000L + i, "t" + i + "@example.com", UserRole.ROLE_CUSTOMER);
        return service.create(traveler, new BookingRequest(departure, 1L, passengers, null,
                new BookingRequest.ContactRequest("Asha Rao", "asha@example.com", "+919876543210"), null));
    }

    /** Sends all requests at the same moment, each on its own thread. Returns how many were refused. */
    private int allAtOnce(long departure, List<List<Integer>> seatsWanted) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        int refused = 0;
        try (ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Boolean>> answers = new ArrayList<>();
            for (int i = 0; i < seatsWanted.size(); i++) {
                int request = i;
                answers.add(threads.submit(() -> {
                    start.await();
                    try {
                        book(request, departure, seatsWanted.get(request));
                        return true;
                    } catch (ConflictException taken) {
                        return false;
                    }
                }));
            }
            start.countDown();
            for (Future<Boolean> answer : answers) {
                // Anything but "booked" or "seat taken" fails the test here.
                if (!answer.get()) {
                    refused++;
                }
            }
        }
        return refused;
    }

    private List<Booking> savedFor(long departure) {
        return bookings.findAll().stream().filter(b -> b.getFlightInstanceId() == departure).toList();
    }

    @Test
    void ofFiveHundredBookingsForOneSeatExactlyOneIsSaved() throws Exception {
        List<List<Integer>> sameSeat = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            sameSeat.add(List.of(11));
        }

        int refused = allAtOnce(9, sameSeat);

        assertThat(refused).isEqualTo(REQUESTS - 1);
        List<Booking> saved = savedFor(9);
        assertThat(saved).hasSize(1);
        assertThat(saved.getFirst().getStatus()).isEqualTo(BookingStatus.PENDING);
        // The refused requests left nothing behind, not even in the audit log.
        assertThat(audit.ofBooking(saved.getFirst().getId())).hasSize(1);
    }

    @Test
    void bookingsThatShareASeatCannotBothBeSaved() throws Exception {
        // Three pairs that all overlap: after the first booking no complete pair is left.
        List<List<Integer>> pairs = List.of(List.of(1, 2), List.of(2, 3), List.of(3, 1));
        List<List<Integer>> wanted = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            wanted.add(pairs.get(i % pairs.size()));
        }

        int refused = allAtOnce(10, wanted);

        assertThat(refused).isEqualTo(REQUESTS - 1);
        assertThat(savedFor(10)).hasSize(1);
    }

    @Test
    void everySeatIsSoldOnceWhenTenTravelersWantEachOfFiftySeats() throws Exception {
        List<List<Integer>> wanted = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            wanted.add(List.of(i % 50));
        }

        int refused = allAtOnce(11, wanted);

        assertThat(refused).isEqualTo(REQUESTS - 50);
        assertThat(bookings.findTakenSeats(wanted.stream().map(seat -> 1100L + seat.getFirst()).distinct().toList(),
                Instant.now())).doesNotHaveDuplicates().hasSize(50);
    }
}
