package com.aryan.skyroute.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings of this service, from config-repo/notification-service.yml. */
@ConfigurationProperties("skyroute.mail")
public record MailSettings(String from) {
}
