package com.ihu.escapehub.source;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties("escapehub.openlibrary")
public record OpenLibraryProperties(
        @DefaultValue("https://openlibrary.org") String baseUrl,
        @DefaultValue("EscapeHub/0.3 (+https://github.com/NikosPanagis/EscapeHub_Project)") String userAgent,
        @DefaultValue("3s") Duration connectTimeout,
        @DefaultValue("5s") Duration readTimeout,
        @DefaultValue("1s") Duration minInterval,
        @DefaultValue("10") int maxResults
) {

    static final int MAX_RESULTS_LIMIT = 100;

    public OpenLibraryProperties {
        requirePositive("connect-timeout", connectTimeout);
        requirePositive("read-timeout", readTimeout);
        if (minInterval == null || minInterval.isNegative()) {
            throw new IllegalArgumentException("escapehub.openlibrary.min-interval must be zero or positive");
        }
        if (maxResults < 1 || maxResults > MAX_RESULTS_LIMIT) {
            throw new IllegalArgumentException(
                    "escapehub.openlibrary.max-results must be between 1 and " + MAX_RESULTS_LIMIT);
        }
    }

    private static void requirePositive(String name, Duration value) {
        if (value == null || value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException("escapehub.openlibrary." + name + " must be positive");
        }
    }
}
