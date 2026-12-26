package com.aryan.skyroute.booking.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.time.ZoneId;

/** Settings of this service, from config-repo/booking-service.yml. */
@ConfigurationProperties("skyroute.booking")
public record BookingSettings(Duration paymentWindow, ZoneId reportingZone) {
}
