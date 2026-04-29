package com.payments.reconciliation.service;

import com.payments.reconciliation.domain.ReconciliationDiscrepancy;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReconciliationDiscrepancyTest {

    @Test
    void factoryProducesExpectedFields() {
        UUID runId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID pspRef = UUID.randomUUID();

        ReconciliationDiscrepancy d = ReconciliationDiscrepancy.of(
                runId,
                ReconciliationDiscrepancy.Classification.AMOUNT_MISMATCH,
                orderId, pspRef,
                Map.of("amount", "100.00"),
                Map.of("amount", "99.00"),
                "WARN");

        assertThat(d.getRunId()).isEqualTo(runId);
        assertThat(d.getClassification()).isEqualTo("AMOUNT_MISMATCH");
        assertThat(d.getOrderId()).isEqualTo(orderId);
        assertThat(d.getPspRefId()).isEqualTo(pspRef);
        assertThat(d.getResolutionStatus()).isEqualTo("OPEN");
        assertThat(d.getDiscrepancyId()).isNotNull();
    }
}
