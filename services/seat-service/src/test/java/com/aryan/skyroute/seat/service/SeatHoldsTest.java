package com.aryan.skyroute.seat.service;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/** The seat holds against a real Redis. Skipped on a machine without Docker. */
@Testcontainers(disabledWithoutDocker = true)
class SeatHoldsTest {

    private static final int REQUESTS = 500;
    private static final Duration TIME_TO_PAY = Duration.ofMinutes(15);

    @Container
    private static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);

    private static LettuceConnectionFactory connections;
    private static StringRedisTemplate redis;
    private static SeatHolds holds;

    @BeforeAll
    static void connect() {
        connections = new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(6379));
        connections.afterPropertiesSet();
        redis = new StringRedisTemplate(connections);
        holds = new SeatHolds(redis);
    }

    @AfterAll
    static void disconnect() {
        connections.destroy();
    }

    @BeforeEach
    void nothingIsHeld() {
        redis.execute((RedisCallback<Object>) connection -> {
            connection.serverCommands().flushAll();
            return null;
        });
    }

    /** Runs every task at the same moment, each on its own thread, and returns their answers in order. */
    private static <T> List<T> allAtOnce(List<Callable<T>> tasks) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<T>> answers = new ArrayList<>();
            for (Callable<T> task : tasks) {
                answers.add(threads.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            List<T> results = new ArrayList<>();
            for (Future<T> answer : answers) {
                results.add(answer.get());
            }
            return results;
        }
    }

    @Test
    void ofFiveHundredRequestsForOneSeatExactlyOneGetsIt() throws Exception {
        List<Callable<Boolean>> bookings = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            String holder = "BOOK" + i;
            bookings.add(() -> holds.hold(holder, List.of(7L), TIME_TO_PAY) == null);
        }

        List<Boolean> got = allAtOnce(bookings);

        assertThat(got).filteredOn(Boolean::booleanValue).hasSize(1);
        assertThat(redis.opsForValue().get("seat:hold:7")).isEqualTo("BOOK" + got.indexOf(true));
        assertThat(holds.held(List.of(7L, 8L))).containsExactly(7L);
    }

    @Test
    void aBookingGetsAllOfItsSeatsOrNone() throws Exception {
        // Three pairs of seats that all overlap: whoever is first leaves no complete pair for anyone else.
        List<List<Long>> pairs = List.of(List.of(1L, 2L), List.of(2L, 3L), List.of(1L, 3L));
        List<Callable<Boolean>> bookings = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            String holder = "BOOK" + i;
            List<Long> pair = pairs.get(i % pairs.size());
            bookings.add(() -> holds.hold(holder, pair, TIME_TO_PAY) == null);
        }

        List<Boolean> got = allAtOnce(bookings);

        assertThat(got).filteredOn(Boolean::booleanValue).hasSize(1);
        int winner = got.indexOf(true);
        // The third seat is still free: nobody who lost kept half of a pair.
        assertThat(holds.held(List.of(1L, 2L, 3L))).containsExactlyInAnyOrderElementsOf(pairs.get(winner % 3));
        assertThat(redis.opsForValue().multiGet(List.of("seat:hold:1", "seat:hold:2", "seat:hold:3")))
                .filteredOn(Objects::nonNull).containsOnly("BOOK" + winner);
    }

    @Test
    void theSameBookingCanAskAgainAndIsToldWhichSeatSomeoneElseHas() {
        assertThat(holds.hold("K7QX2M", List.of(1L, 2L), TIME_TO_PAY)).isNull();
        assertThat(holds.hold("K7QX2M", List.of(1L, 2L), TIME_TO_PAY)).isNull();

        assertThat(holds.hold("ZZ9PLM", List.of(3L, 2L), TIME_TO_PAY)).isEqualTo(2L);
        assertThat(holds.held(Set.of(3L))).isEmpty();
    }

    @Test
    void onlyTheHolderCanRelease() {
        holds.hold("K7QX2M", List.of(1L, 2L), TIME_TO_PAY);

        holds.release("ZZ9PLM", List.of(1L, 2L));
        assertThat(holds.held(List.of(1L, 2L))).containsExactlyInAnyOrder(1L, 2L);

        holds.release("K7QX2M", List.of(1L));
        assertThat(holds.held(List.of(1L, 2L))).containsExactly(2L);
        // Sold seats lose their hold whoever had it.
        holds.clear(List.of(2L));
        assertThat(holds.held(List.of(1L, 2L))).isEmpty();
    }

    @Test
    void aHoldEndsByItselfWhenTheTimeToPayIsOver() throws Exception {
        holds.hold("K7QX2M", List.of(1L), Duration.ofMillis(300));
        assertThat(redis.getExpire("seat:hold:1")).isNotNegative();
        assertThat(holds.hold("ZZ9PLM", List.of(1L), TIME_TO_PAY)).isEqualTo(1L);

        Thread.sleep(400);

        assertThat(holds.hold("ZZ9PLM", List.of(1L), TIME_TO_PAY)).isNull();
        // The first booking gives back a seat it no longer has: the new holder keeps it.
        holds.release("K7QX2M", List.of(1L));
        assertThat(holds.held(List.of(1L))).containsExactly(1L);
    }
}
