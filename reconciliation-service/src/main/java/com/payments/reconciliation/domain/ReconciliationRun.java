package com.payments.reconciliation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_runs")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReconciliationRun {

    @Id
    @Column(name = "run_id")
    private UUID runId;

    @Column(name = "run_type", nullable = false, length = 32)
    private String runType;

    @Column(name = "window_start", nullable = false)
    private Instant windowStart;

    @Column(name = "window_end", nullable = false)
    private Instant windowEnd;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "total_psp", nullable = false)
    private int totalPsp;

    @Column(name = "total_internal", nullable = false)
    private int totalInternal;

    @Column(name = "discrepancy_count", nullable = false)
    private int discrepancyCount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> summary;

    public static ReconciliationRun start(String runType, Instant windowStart, Instant windowEnd) {
        ReconciliationRun r = new ReconciliationRun();
        r.runId = UUID.randomUUID();
        r.runType = runType;
        r.windowStart = windowStart;
        r.windowEnd = windowEnd;
        r.startedAt = Instant.now();
        r.status = "RUNNING";
        return r;
    }

    public void complete(int totalPsp, int totalInternal, int discrepancyCount) {
        this.totalPsp = totalPsp;
        this.totalInternal = totalInternal;
        this.discrepancyCount = discrepancyCount;
        this.completedAt = Instant.now();
        this.status = "COMPLETED";
    }
}
