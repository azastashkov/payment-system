package com.payments.loadclient;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoadClientPropertiesTest {

    @Test
    void appliesDefaultsForMissingValues() {
        LoadClientProperties p = new LoadClientProperties(
                null, 0, 0, 0, -0.1, null, null, null, true, 0);
        assertThat(p.targetUrl()).isEqualTo("http://localhost:8080");
        assertThat(p.rps()).isEqualTo(100);
        assertThat(p.durationSeconds()).isEqualTo(60);
        assertThat(p.concurrency()).isEqualTo(50);
        assertThat(p.verifySampleRate()).isEqualTo(0.1);
        assertThat(p.verifyTimeoutSeconds()).isEqualTo(30);
    }

    @Test
    void preservesValidValues() {
        LoadClientProperties p = new LoadClientProperties(
                "http://target", 200, 30, 25, 0.5, null, null, null, true, 60);
        assertThat(p.rps()).isEqualTo(200);
        assertThat(p.durationSeconds()).isEqualTo(30);
        assertThat(p.concurrency()).isEqualTo(25);
        assertThat(p.verifySampleRate()).isEqualTo(0.5);
    }
}
