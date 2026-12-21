package com.campus.erp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Blocks production boot when JWT or gateway secrets are still the local defaults.
 */
@Component
public class SecureSecretsValidator {

    private static final Logger log = LoggerFactory.getLogger(SecureSecretsValidator.class);
    private static final String DEFAULT_JWT = "campus-erp-local-dev-secret-change-me-32";
    private static final Set<String> LOCAL_PROFILES = Set.of("default", "local", "dev", "test");

    private final CampusProperties properties;
    private final Environment environment;

    public SecureSecretsValidator(CampusProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void validate() {
        boolean productionLike = Arrays.stream(environment.getActiveProfiles())
                .map(profile -> profile.toLowerCase(Locale.ROOT))
                .anyMatch(profile -> profile.equals("prod") || profile.equals("production"));
        boolean onlyLocal = Arrays.stream(environment.getActiveProfiles())
                .map(profile -> profile.toLowerCase(Locale.ROOT))
                .allMatch(LOCAL_PROFILES::contains);
        boolean requireSecure = productionLike
                || properties.isRequireSecureSecrets()
                || Boolean.parseBoolean(environment.getProperty("campus.require-secure-secrets", "false"));

        if (!requireSecure) {
            if (CampusProperties.Gateway.DEFAULT_SECRET.equals(properties.getGateway().getSecret())
                    || DEFAULT_JWT.equals(properties.getJwt().getSecret())) {
                if (onlyLocal || environment.getActiveProfiles().length == 0) {
                    log.warn("Using local default JWT/gateway secrets. Set CAMPUS_JWT_SECRET and CAMPUS_GATEWAY_SECRET before production.");
                }
            }
            return;
        }

        if (CampusProperties.Gateway.DEFAULT_SECRET.equals(properties.getGateway().getSecret())) {
            throw new IllegalStateException("CAMPUS_GATEWAY_SECRET must be set to a non-default value in this environment");
        }
        if (properties.getJwt().getSecret() == null
                || properties.getJwt().getSecret().isBlank()
                || DEFAULT_JWT.equals(properties.getJwt().getSecret())) {
            throw new IllegalStateException("CAMPUS_JWT_SECRET must be set to a non-default value in this environment");
        }
    }
}
