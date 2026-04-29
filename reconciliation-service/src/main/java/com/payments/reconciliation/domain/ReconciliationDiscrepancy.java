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
@Table(name = "reconciliation_discrepancies")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReconciliationDiscrepancy {

    public enum Classification {
        ORPHAN_IN_PSP,
        MISSING_IN_PSP,
        AMOUNT_MISMATCH,
        STATUS_MISMATCH,
        LEDGER_MISSING,
        LEDGER_UNBALANCED
    }

    @Id
    @Column(name = "discrepancy_id")
    private UUID discrepancyId;

    @Column(name = "run_id", nullable = false)
    private UUID runId;

    @Column(nullable = false, length = 32)
    private String classification;

    @Column(name = "order_id")
    private UUID orderId;

    @Column(name = "psp_ref_id")
    private UUID pspRefId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> expected;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> actual;

    @Column(nullable = false, length = 16)
    private String severity;

    @Column(name = "resolution_status", nullable = false, length = 16)
    private String resolutionStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static ReconciliationDiscrepancy of(UUID runId, Classification classification, UUID orderId, UUID pspRefId,
                                                Map<String, Object> expected, Map<String, Object> actual,
                                                String severity) {
        ReconciliationDiscrepancy d = new ReconciliationDiscrepancy();
        d.discrepancyId = UUID.randomUUID();
        d.runId = runId;
        d.classification = classification.name();
        d.orderId = orderId;
        d.pspRefId = pspRefId;
        d.expected = expected;
        d.actual = actual;
        d.severity = severity;
        d.resolutionStatus = "OPEN";
        d.createdAt = Instant.now();
        return d;
    }
}
