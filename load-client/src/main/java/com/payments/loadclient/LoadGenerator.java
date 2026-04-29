package com.payments.loadclient;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.HdrHistogram.Histogram;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Component
@Slf4j
public class LoadGenerator implements ApplicationRunner {

    private final LoadClientProperties props;
    private final TokenProvider tokenProvider;
    private final RestClient client;
    private final Counter sentCounter;
    private final Counter successCounter;
    private final Counter failureCounter;
    private final Timer latencyTimer;

    private final List<UUID> sellers;
    private final List<UUID> buyers;
    private final Random random = new Random();

    public LoadGenerator(LoadClientProperties props, TokenProvider tokenProvider,
                         RestClient.Builder builder, MeterRegistry meterRegistry) {
        this.props = props;
        this.tokenProvider = tokenProvider;
        this.client = builder.baseUrl(props.targetUrl()).build();
        this.sentCounter = Counter.builder("loadclient_requests_total").tag("result", "sent").register(meterRegistry);
        this.successCounter = Counter.builder("loadclient_requests_total").tag("result", "success").register(meterRegistry);
        this.failureCounter = Counter.builder("loadclient_requests_total").tag("result", "failure").register(meterRegistry);
        this.latencyTimer = Timer.builder("loadclient_latency_seconds")
                .publishPercentileHistogram()
                .register(meterRegistry);

        this.sellers = java.util.stream.Stream.generate(UUID::randomUUID).limit(10).toList();
        this.buyers = java.util.stream.Stream.generate(UUID::randomUUID).limit(50).toList();
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!props.enabled()) {
            log.info("LoadGenerator disabled (loadclient.enabled=false). Exiting.");
            return;
        }
        log.info("Starting load test: rps={} duration={}s concurrency={} target={}",
                props.rps(), props.durationSeconds(), props.concurrency(), props.targetUrl());

        Histogram histogram = new Histogram(3);
        AtomicLong sent = new AtomicLong();
        AtomicLong success = new AtomicLong();
        AtomicLong failure = new AtomicLong();

        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        Semaphore concurrency = new Semaphore(props.concurrency());

        Instant deadline = Instant.now().plusSeconds(props.durationSeconds());
        long intervalNs = 1_000_000_000L / props.rps();
        long nextTickNs = System.nanoTime();

        while (Instant.now().isBefore(deadline)) {
            long now = System.nanoTime();
            if (now < nextTickNs) {
                long sleep = nextTickNs - now;
                if (sleep > 1_000_000) {
                    Thread.sleep(sleep / 1_000_000, (int) (sleep % 1_000_000));
                }
            }
            nextTickNs += intervalNs;

            concurrency.acquire();
            executor.submit(() -> {
                try {
                    long t0 = System.nanoTime();
                    boolean ok = sendOne();
                    long elapsed = System.nanoTime() - t0;
                    histogram.recordValue(Math.max(1, elapsed / 1_000));
                    sent.incrementAndGet();
                    sentCounter.increment();
                    latencyTimer.record(Duration.ofNanos(elapsed));
                    if (ok) { success.incrementAndGet(); successCounter.increment(); }
                    else { failure.incrementAndGet(); failureCounter.increment(); }
                } finally {
                    concurrency.release();
                }
            });
        }

        executor.shutdown();
        if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
            executor.shutdownNow();
        }

        log.info("=== LOAD TEST SUMMARY ===");
        log.info("sent={} success={} failure={} successRate={}%",
                sent.get(), success.get(), failure.get(),
                sent.get() == 0 ? 0 : (success.get() * 100.0 / sent.get()));
        log.info("p50={}us p95={}us p99={}us p99.9={}us max={}us",
                histogram.getValueAtPercentile(50.0),
                histogram.getValueAtPercentile(95.0),
                histogram.getValueAtPercentile(99.0),
                histogram.getValueAtPercentile(99.9),
                histogram.getMaxValue());
        log.info("=========================");
    }

    private boolean sendOne() {
        String idempotencyKey = UUID.randomUUID().toString();
        UUID seller = sellers.get(random.nextInt(sellers.size()));
        UUID buyer = buyers.get(random.nextInt(buyers.size()));
        BigDecimal amount = new BigDecimal(100 + random.nextInt(50_000)).setScale(2);

        Map<String, Object> body = new HashMap<>();
        body.put("buyerId", buyer.toString());
        body.put("sellerId", seller.toString());
        body.put("amount", amount);
        body.put("currency", "USD");
        body.put("type", "PAY_IN");

        try {
            String token = tokenProvider.token();
            var request = client.post()
                    .uri("/api/v1/payments")
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON);
            if (token != null) {
                request = request.header("Authorization", "Bearer " + token);
            }
            request.body(body).retrieve().toBodilessEntity();
            return true;
        } catch (Exception e) {
            if (random.nextInt(100) < 5) {
                log.debug("send failed: {}", e.getMessage());
            }
            return false;
        }
    }
}
