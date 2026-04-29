package com.payments.ledger.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "journal_entries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JournalEntry {

    @Id
    @Column(name = "entry_id")
    private UUID entryId;

    @Column(name = "txn_ref", nullable = false)
    private UUID txnRef;

    @Column(name = "txn_type", nullable = false, length = 32)
    private String txnType;

    @Column(length = 256)
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static JournalEntry create(UUID txnRef, String txnType, String description) {
        JournalEntry e = new JournalEntry();
        e.entryId = UUID.randomUUID();
        e.txnRef = txnRef;
        e.txnType = txnType;
        e.description = description;
        e.createdAt = Instant.now();
        return e;
    }
}
