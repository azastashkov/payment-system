package com.payments.reconciliation.repository;

import com.payments.reconciliation.domain.ReconciliationDiscrepancy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReconciliationDiscrepancyRepository extends JpaRepository<ReconciliationDiscrepancy, UUID> {

    List<ReconciliationDiscrepancy> findByRunId(UUID runId);
}
