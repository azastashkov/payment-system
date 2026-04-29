package com.payments.pspmock.service;

import com.payments.pspmock.api.PspChargeRequest;
import com.payments.pspmock.api.PspChargeResponse;
import com.payments.pspmock.domain.PspStatus;
import com.payments.pspmock.domain.PspTransaction;
import com.payments.pspmock.repository.PspTransactionRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Slf4j
public class PspMockService {

    private final PspTransactionRepository repository;
    private final PspBehaviorSimulator simulator;
    private final Counter chargeCounter;
    private final Counter successCounter;
    private final Counter failureCounter;
    private final Timer latencyTimer;

    public PspMockService(PspTransactionRepository repository,
                          PspBehaviorSimulator simulator,
                          MeterRegistry meterRegistry) {
        this.repository = repository;
        this.simulator = simulator;
        this.chargeCounter = Counter.builder("psp_calls_total").tag("operation", "charge").register(meterRegistry);
        this.successCounter = Counter.builder("psp_outcomes_total").tag("result", "success").register(meterRegistry);
        this.failureCounter = Counter.builder("psp_outcomes_total").tag("result", "failure").register(meterRegistry);
        this.latencyTimer = Timer.builder("psp_call_duration_seconds")
                .publishPercentileHistogram()
                .register(meterRegistry);
    }

    @Transactional
    public PspChargeResponse process(String operation, PspChargeRequest request) {
        chargeCounter.increment();
        long start = System.nanoTime();

        // Idempotency: if already processed, return existing
        var existing = repository.findByExternalRefId(request.externalRefId());
        if (existing.isPresent()) {
            PspTransaction tx = existing.get();
            log.info("Idempotent replay for externalRefId={} → {}", request.externalRefId(), tx.getStatus());
            return new PspChargeResponse(
                    tx.getPspRefId(),
                    tx.getExternalRefId(),
                    tx.getStatus(),
                    tx.getFailureReason(),
                    tx.getSimulatedDelayMs()
            );
        }

        var outcome = simulator.simulate();

        try {
            if (outcome.latencyMs() > 0) {
                Thread.sleep(outcome.latencyMs());
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }

        if (outcome.simulateTimeout()) {
            // Persist as PENDING/UNKNOWN; surface 504 to caller
            PspTransaction tx = PspTransaction.create(
                    request.externalRefId(), operation, request.amount(), request.currency(),
                    PspStatus.UNKNOWN, outcome.latencyMs(), outcome.failureReason()
            );
            repository.save(tx);
            failureCounter.increment();
            latencyTimer.record(java.time.Duration.ofNanos(System.nanoTime() - start));
            throw new SimulatedTimeoutException(tx.getPspRefId());
        }

        PspTransaction tx = PspTransaction.create(
                request.externalRefId(), operation, request.amount(), request.currency(),
                outcome.status(), outcome.latencyMs(), outcome.failureReason()
        );
        repository.save(tx);

        if (outcome.status() == PspStatus.SUCCESS) {
            successCounter.increment();
        } else {
            failureCounter.increment();
        }
        latencyTimer.record(java.time.Duration.ofNanos(System.nanoTime() - start));

        return new PspChargeResponse(
                tx.getPspRefId(),
                tx.getExternalRefId(),
                tx.getStatus(),
                tx.getFailureReason(),
                tx.getSimulatedDelayMs()
        );
    }

    @Transactional(readOnly = true)
    public PspTransaction findByPspRefId(java.util.UUID pspRefId) {
        return repository.findById(pspRefId).orElseThrow(() -> new TransactionNotFoundException(pspRefId));
    }

    @Transactional(readOnly = true)
    public List<PspTransaction> listSince(Instant since) {
        return repository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(since);
    }

    public static class SimulatedTimeoutException extends RuntimeException {
        public SimulatedTimeoutException(java.util.UUID ref) {
            super("Simulated PSP timeout for " + ref);
        }
    }

    public static class TransactionNotFoundException extends RuntimeException {
        public TransactionNotFoundException(java.util.UUID ref) {
            super("PSP transaction not found: " + ref);
        }
    }
}
