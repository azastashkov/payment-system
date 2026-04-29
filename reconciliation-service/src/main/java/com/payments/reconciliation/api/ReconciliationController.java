package com.payments.reconciliation.api;

import com.payments.reconciliation.domain.ReconciliationRun;
import com.payments.reconciliation.service.ReconciliationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reconciliation")
public class ReconciliationController {

    private final ReconciliationService service;

    public ReconciliationController(ReconciliationService service) {
        this.service = service;
    }

    @PostMapping("/run")
    public ResponseEntity<Map<String, Object>> trigger(@RequestParam(defaultValue = "60") int windowMinutes) {
        Instant end = Instant.now();
        Instant start = end.minus(windowMinutes, ChronoUnit.MINUTES);
        ReconciliationRun run = service.runReconciliation("AD_HOC", start, end);
        return ResponseEntity.ok(Map.of(
                "runId", run.getRunId(),
                "status", run.getStatus(),
                "discrepancyCount", run.getDiscrepancyCount(),
                "totalPsp", run.getTotalPsp()
        ));
    }

    @GetMapping("/runs")
    public ResponseEntity<List<Map<String, Object>>> listRuns(@RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(service.recentRuns(limit).stream().<Map<String, Object>>map(r -> Map.of(
                "runId", r.getRunId(),
                "runType", r.getRunType(),
                "status", r.getStatus(),
                "startedAt", r.getStartedAt(),
                "completedAt", r.getCompletedAt() == null ? "" : r.getCompletedAt(),
                "discrepancyCount", r.getDiscrepancyCount()
        )).toList());
    }
}
