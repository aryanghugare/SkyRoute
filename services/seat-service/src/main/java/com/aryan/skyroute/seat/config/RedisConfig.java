package com.aryan.skyroute.seat.config;

import io.lettuce.core.ClientOptions;
import org.springframework.boot.data.redis.autoconfigure.LettuceClientOptionsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedisConfig {

    /**
     * While Redis is away, a command fails at once. By default it would wait for the connection to come
     * back until the timeout, and every booking would be slower by that time.
     */
    @Bean
    public LettuceClientOptionsBuilderCustomizer failAtOnceWithoutRedis() {
        return options -> options.disconnectedBehavior(ClientOptions.DisconnectedBehavior.REJECT_COMMANDS);
    }
}
