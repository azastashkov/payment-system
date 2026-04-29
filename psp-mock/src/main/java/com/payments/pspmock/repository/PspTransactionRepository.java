package com.payments.pspmock.repository;

import com.payments.pspmock.domain.PspTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PspTransactionRepository extends JpaRepository<PspTransaction, UUID> {

    Optional<PspTransaction> findByExternalRefId(UUID externalRefId);

    List<PspTransaction> findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(Instant since);
}
