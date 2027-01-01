package com.aryan.skyroute.seat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The seats travelers are paying for right now. Each held seat is one key in Redis with the booking
 * reference as its value, and Redis deletes the key by itself when the time to pay is over.
 *
 * <p>Taking several seats is one Lua script, and Redis runs a script as a whole: of many requests for the
 * same seat at the same moment exactly one gets it, and a booking gets all of its seats or none.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeatHolds {

    private static final String PREFIX = "seat:hold:";

    /** Returns 0 when every seat is held for ARGV[1] now, else the position of a seat somebody else has. */
    private static final RedisScript<Long> HOLD = RedisScript.of("""
            for i, key in ipairs(KEYS) do
              local holder = redis.call('GET', key)
              if holder and holder ~= ARGV[1] then
                return i
              end
            end
            for _, key in ipairs(KEYS) do
              redis.call('SET', key, ARGV[1], 'PX', ARGV[2])
            end
            return 0
            """, Long.class);

    /** Deletes only what ARGV[1] holds: the seat may have gone to somebody else after it expired. */
    private static final RedisScript<Long> RELEASE = RedisScript.of("""
            local released = 0
            for _, key in ipairs(KEYS) do
              if redis.call('GET', key) == ARGV[1] then
                released = released + redis.call('DEL', key)
              end
            end
            return released
            """, Long.class);

    private final StringRedisTemplate redis;

    /**
     * Holds all of these seats for the holder, or none of them.
     *
     * @return null when the seats are held, else the id of a seat that somebody else holds
     * @throws DataAccessException when Redis cannot be reached
     */
    public Long hold(String holder, List<Long> seatInstanceIds, Duration time) {
        Long taken = redis.execute(HOLD, keys(seatInstanceIds), holder, String.valueOf(time.toMillis()));
        return taken == null || taken == 0 ? null : seatInstanceIds.get(taken.intValue() - 1);
    }

    /** Frees the seats the holder still has. Without Redis they are free when their time is over. */
    public void release(String holder, Collection<Long> seatInstanceIds) {
        try {
            redis.execute(RELEASE, keys(seatInstanceIds), holder);
        } catch (DataAccessException e) {
            log.warn("Seat holds of {} cannot be released: {}", holder, e.toString());
        }
    }

    /** The seats are sold, so nobody holds them any more. */
    public void clear(Collection<Long> seatInstanceIds) {
        try {
            redis.delete(keys(seatInstanceIds));
        } catch (DataAccessException e) {
            log.warn("Seat holds cannot be cleared: {}", e.toString());
        }
    }

    /**
     * Which of these seats are held right now. Without Redis the answer is "none": the seat map then shows
     * a held seat as free, and booking-service still refuses it because of the unpaid booking in its database.
     */
    public Set<Long> held(Collection<Long> seatInstanceIds) {
        if (seatInstanceIds.isEmpty()) {
            return Set.of();
        }
        List<Long> ids = List.copyOf(seatInstanceIds);
        try {
            List<String> holders = redis.opsForValue().multiGet(keys(ids));
            Set<Long> held = new HashSet<>();
            for (int i = 0; holders != null && i < ids.size(); i++) {
                if (holders.get(i) != null) {
                    held.add(ids.get(i));
                }
            }
            return held;
        } catch (DataAccessException e) {
            log.warn("Seat holds cannot be read: {}", e.toString());
            return Set.of();
        }
    }

    private static List<String> keys(Collection<Long> seatInstanceIds) {
        List<String> keys = new ArrayList<>(seatInstanceIds.size());
        for (Long id : seatInstanceIds) {
            keys.add(PREFIX + id);
        }
        return keys;
    }
}
