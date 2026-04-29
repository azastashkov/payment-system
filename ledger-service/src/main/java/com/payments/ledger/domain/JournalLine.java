package com.payments.ledger.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "journal_lines")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JournalLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "line_id")
    private Long lineId;

    @Column(name = "entry_id", nullable = false)
    private UUID entryId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal debit;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal credit;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static JournalLine debit(UUID entryId, UUID accountId, BigDecimal amount, String currency) {
        return create(entryId, accountId, amount, BigDecimal.ZERO, currency);
    }

    public static JournalLine credit(UUID entryId, UUID accountId, BigDecimal amount, String currency) {
        return create(entryId, accountId, BigDecimal.ZERO, amount, currency);
    }

    private static JournalLine create(UUID entryId, UUID accountId, BigDecimal debit, BigDecimal credit, String currency) {
        if (debit.signum() < 0 || credit.signum() < 0) {
            throw new IllegalArgumentException("debit/credit must be >= 0");
        }
        if (debit.signum() > 0 && credit.signum() > 0) {
            throw new IllegalArgumentException("a journal line is either debit or credit, not both");
        }
        JournalLine l = new JournalLine();
        l.entryId = entryId;
        l.accountId = accountId;
        l.debit = debit;
        l.credit = credit;
        l.currency = currency;
        l.createdAt = Instant.now();
        return l;
    }
}
