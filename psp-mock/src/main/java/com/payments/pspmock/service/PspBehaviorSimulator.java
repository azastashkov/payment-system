package com.payments.pspmock.service;

import com.payments.pspmock.config.PspBehaviorProperties;
import com.payments.pspmock.domain.PspStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class PspBehaviorSimulator {

    private final PspBehaviorProperties props;
    private final Random random;

    @Autowired
    public PspBehaviorSimulator(PspBehaviorProperties props) {
        this(props, ThreadLocalRandom.current());
    }

    PspBehaviorSimulator(PspBehaviorProperties props, Random random) {
        this.props = props;
        this.random = random;
    }

    public Outcome simulate() {
        double roll = random.nextDouble();
        int latency = props.latencyMsMin() == props.latencyMsMax()
                ? props.latencyMsMin()
                : props.latencyMsMin() + random.nextInt(props.latencyMsMax() - props.latencyMsMin() + 1);

        if (roll < props.timeoutRate()) {
            return new Outcome(PspStatus.UNKNOWN, latency, "simulated timeout", true);
        }
        double afterTimeout = roll - props.timeoutRate();
        double remaining = 1.0 - props.timeoutRate();
        double scaledRoll = remaining > 0 ? afterTimeout / remaining : 0.0;

        if (scaledRoll < props.successRate()) {
            return new Outcome(PspStatus.SUCCESS, latency, null, false);
        }
        return new Outcome(PspStatus.FAILED, latency, "simulated decline", false);
    }

    public record Outcome(PspStatus status, int latencyMs, String failureReason, boolean simulateTimeout) {}
}
