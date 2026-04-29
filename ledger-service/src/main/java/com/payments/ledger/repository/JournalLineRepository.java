package com.payments.ledger.repository;

import com.payments.ledger.domain.JournalLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface JournalLineRepository extends JpaRepository<JournalLine, Long> {

    List<JournalLine> findByEntryId(UUID entryId);

    @Query("SELECT COALESCE(SUM(l.credit) - SUM(l.debit), 0) FROM JournalLine l WHERE l.accountId = :accountId")
    BigDecimal computeBalance(UUID accountId);
}
