package com.payments.reconciliation.service;

import com.payments.reconciliation.client.PspAdminClient;
import com.payments.reconciliation.domain.ReconciliationDiscrepancy;
import com.payments.reconciliation.domain.ReconciliationRun;
import com.payments.reconciliation.repository.ReconciliationDiscrepancyRepository;
import com.payments.reconciliation.repository.ReconciliationRunRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@Slf4j
public class ReconciliationService {

    private final PspAdminClient pspClient;
    private final ReconciliationRunRepository runRepository;
    private final ReconciliationDiscrepancyRepository discrepancyRepository;
    private final MeterRegistry meterRegistry;
    private final Map<String, Counter> discrepancyCounters = new ConcurrentHashMap<>();

    public ReconciliationService(PspAdminClient pspClient,
                                  ReconciliationRunRepository runRepository,
                                  ReconciliationDiscrepancyRepository discrepancyRepository,
                                  MeterRegistry meterRegistry) {
        this.pspClient = pspClient;
        this.runRepository = runRepository;
        this.discrepancyRepository = discrepancyRepository;
        this.meterRegistry = meterRegistry;
    }

    @Scheduled(fixedDelayString = "${reconciliation.interval-ms:300000}", initialDelay = 60_000)
    @SchedulerLock(name = "reconciliationRun", lockAtMostFor = "5m", lockAtLeastFor = "1m")
    @Transactional
    public void scheduledRun() {
        Instant windowEnd = Instant.now();
        Instant windowStart = windowEnd.minus(15, ChronoUnit.MINUTES);
        runReconciliation("SCHEDULED", windowStart, windowEnd);
    }

    @Transactional
    public ReconciliationRun runReconciliation(String runType, Instant windowStart, Instant windowEnd) {
        log.info("Starting reconciliation run window={}..{}", windowStart, windowEnd);
        ReconciliationRun run = runRepository.save(ReconciliationRun.start(runType, windowStart, windowEnd));

        AtomicInteger pspCount = new AtomicInteger(0);
        AtomicInteger discrepancyCount = new AtomicInteger(0);

        try {
            List<Map<String, Object>> pspTxns = pspClient.listSince(windowStart);
            pspCount.set(pspTxns.size());

            for (Map<String, Object> psp : pspTxns) {
                Object externalRefId = psp.get("externalRefId");
                Object status = psp.get("status");
                Object pspRefId = psp.get("pspRefId");
                if (externalRefId == null) continue;

                // For this minimal implementation we treat any PSP txn whose status is UNKNOWN
                // as a potential discrepancy (could indicate retried timeout).
                if ("UNKNOWN".equals(status)) {
                    UUID orderId = UUID.fromString(externalRefId.toString());
                    UUID pspRef = pspRefId == null ? null : UUID.fromString(pspRefId.toString());
                    var d = ReconciliationDiscrepancy.of(
                            run.getRunId(),
                            ReconciliationDiscrepancy.Classification.STATUS_MISMATCH,
                            orderId,
                            pspRef,
                            Map.of("expected", "SUCCESS or FAILED"),
                            Map.of("actual", "UNKNOWN"),
                            "WARN"
                    );
                    discrepancyRepository.save(d);
                    discrepancyCount.incrementAndGet();
                    counterFor(d.getClassification()).increment();
                }
            }

            run.complete(pspCount.get(), pspCount.get(), discrepancyCount.get());
            return runRepository.save(run);
        } catch (Exception e) {
            log.error("Reconciliation run failed", e);
            run.complete(pspCount.get(), 0, discrepancyCount.get());
            return runRepository.save(run);
        }
    }

    @Transactional(readOnly = true)
    public List<ReconciliationDiscrepancy> findDiscrepancies(UUID runId) {
        return discrepancyRepository.findByRunId(runId);
    }

    @Transactional(readOnly = true)
    public List<ReconciliationRun> recentRuns(int limit) {
        return runRepository.findAllByOrderByStartedAtDesc(
                org.springframework.data.domain.PageRequest.of(0, limit)).getContent();
    }

    private Counter counterFor(String classification) {
        return discrepancyCounters.computeIfAbsent(classification, c ->
                Counter.builder("reconciliation_discrepancies_total")
                        .tag("type", c).register(meterRegistry));
    }
}
