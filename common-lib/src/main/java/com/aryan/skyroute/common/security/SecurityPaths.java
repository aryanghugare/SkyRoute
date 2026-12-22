package com.aryan.skyroute.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/**
 * Paths a service serves without a login, set in its config-repo file.
 *
 * @param publicPaths    open for every method, e.g. /auth/**
 * @param publicGetPaths open for reading only, e.g. /api/airports/**
 */
@ConfigurationProperties("skyroute.security")
public record SecurityPaths(@DefaultValue List<String> publicPaths, @DefaultValue List<String> publicGetPaths) {
}
