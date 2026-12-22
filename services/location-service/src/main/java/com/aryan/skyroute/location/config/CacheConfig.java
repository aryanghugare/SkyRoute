package com.aryan.skyroute.location.config;

import com.aryan.skyroute.common.dto.AirportResponse;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;

/**
 * Airports are read on every search and almost never change. Every edit clears both caches. The
 * short TTL covers the one gap: an edit made while Redis is down cannot clear the old copy.
 * Values are plain JSON of a fixed type, without class names inside.
 */
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    public static final String AIRPORT = "airport";
    public static final String AIRPORT_LIST = "airport-list";

    @Bean
    RedisCacheManagerBuilderCustomizer airportCaches(JsonMapper json) {
        JavaType one = json.constructType(AirportResponse.class);
        JavaType list = json.getTypeFactory().constructCollectionType(List.class, AirportResponse.class);
        // transactionAware: clear the cache only after the change is committed
        return builder -> builder.transactionAware()
                .withCacheConfiguration(AIRPORT, cacheOf(json, one))
                .withCacheConfiguration(AIRPORT_LIST, cacheOf(json, list));
    }

    private static RedisCacheConfiguration cacheOf(JsonMapper json, JavaType type) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .prefixCacheNameWith("location:")
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(json, type)));
    }

    /** Redis being down never fails a request: log it and let the database answer. */
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }
}
