package com.payments.pspmock.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "psp.behavior")
public record PspBehaviorProperties(
        double successRate,
        double timeoutRate,
        int latencyMsMin,
        int latencyMsMax
) {
    public PspBehaviorProperties {
        if (successRate < 0 || successRate > 1) {
            throw new IllegalArgumentException("successRate must be in [0,1]");
        }
        if (timeoutRate < 0 || timeoutRate > 1) {
            throw new IllegalArgumentException("timeoutRate must be in [0,1]");
        }
        if (latencyMsMin < 0 || latencyMsMax < latencyMsMin) {
            throw new IllegalArgumentException("invalid latency range");
        }
    }
}
