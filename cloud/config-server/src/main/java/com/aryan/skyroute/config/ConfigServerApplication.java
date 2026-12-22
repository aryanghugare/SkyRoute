package com.aryan.skyroute.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Central configuration. On startup a service asks for its settings, e.g. GET /booking-service/default,
 * and gets config-repo/application.yml (shared) overlaid with config-repo/booking-service.yml (its own).
 */
@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}
