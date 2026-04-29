package com.payments.loadclient;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "loadclient")
public record LoadClientProperties(
        String targetUrl,
        int rps,
        int durationSeconds,
        int concurrency,
        double verifySampleRate,
        String oauthTokenUrl,
        String oauthClientId,
        String oauthClientSecret,
        boolean enabled,
        int verifyTimeoutSeconds
) {
    public LoadClientProperties {
        if (targetUrl == null || targetUrl.isBlank()) targetUrl = "http://localhost:8080";
        if (rps <= 0) rps = 100;
        if (durationSeconds <= 0) durationSeconds = 60;
        if (concurrency <= 0) concurrency = 50;
        if (verifySampleRate < 0) verifySampleRate = 0.1;
        if (verifyTimeoutSeconds <= 0) verifyTimeoutSeconds = 30;
    }
}
