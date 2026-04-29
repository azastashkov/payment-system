package com.payments.pspmock.service;

import com.payments.pspmock.config.PspBehaviorProperties;
import com.payments.pspmock.domain.PspStatus;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class PspBehaviorSimulatorTest {

    @Test
    void allSuccessWhenSuccessRateIsOne() {
        var simulator = new PspBehaviorSimulator(
                new PspBehaviorProperties(1.0, 0.0, 0, 0),
                new Random(42));
        for (int i = 0; i < 100; i++) {
            assertThat(simulator.simulate().status()).isEqualTo(PspStatus.SUCCESS);
        }
    }

    @Test
    void allTimeoutWhenTimeoutRateIsOne() {
        var simulator = new PspBehaviorSimulator(
                new PspBehaviorProperties(0.5, 1.0, 0, 0),
                new Random(42));
        for (int i = 0; i < 50; i++) {
            var outcome = simulator.simulate();
            assertThat(outcome.simulateTimeout()).isTrue();
            assertThat(outcome.status()).isEqualTo(PspStatus.UNKNOWN);
        }
    }

    @Test
    void mixedDistributionApproximatesSuccessRate() {
        var simulator = new PspBehaviorSimulator(
                new PspBehaviorProperties(0.8, 0.0, 0, 0),
                new Random(42));
        int success = 0;
        int total = 5000;
        for (int i = 0; i < total; i++) {
            if (simulator.simulate().status() == PspStatus.SUCCESS) {
                success++;
            }
        }
        double observed = (double) success / total;
        assertThat(observed).isBetween(0.77, 0.83);
    }

    @Test
    void latencyWithinConfiguredRange() {
        var simulator = new PspBehaviorSimulator(
                new PspBehaviorProperties(1.0, 0.0, 50, 200),
                new Random(42));
        for (int i = 0; i < 100; i++) {
            int latency = simulator.simulate().latencyMs();
            assertThat(latency).isBetween(50, 200);
        }
    }

    @Test
    void rejectsInvalidProperties() {
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> new PspBehaviorProperties(1.5, 0, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> new PspBehaviorProperties(0.5, 0, 100, 50))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
