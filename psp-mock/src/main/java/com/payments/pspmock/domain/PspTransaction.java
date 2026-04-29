package com.payments.pspmock.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "psp_transactions")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PspTransaction {

    @Id
    @Column(name = "psp_ref_id")
    private UUID pspRefId;

    @Column(name = "external_ref_id", nullable = false, unique = true)
    private UUID externalRefId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PspStatus status;

    @Column(name = "operation", length = 16)
    private String operation;

    @Column(name = "simulated_delay_ms")
    private Integer simulatedDelayMs;

    @Column(name = "failure_reason", length = 128)
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static PspTransaction create(UUID externalRefId,
                                        String operation,
                                        BigDecimal amount,
                                        String currency,
                                        PspStatus status,
                                        Integer simulatedDelayMs,
                                        String failureReason) {
        Instant now = Instant.now();
        PspTransaction tx = new PspTransaction();
        tx.pspRefId = UUID.randomUUID();
        tx.externalRefId = externalRefId;
        tx.operation = operation;
        tx.amount = amount;
        tx.currency = currency;
        tx.status = status;
        tx.simulatedDelayMs = simulatedDelayMs;
        tx.failureReason = failureReason;
        tx.createdAt = now;
        tx.updatedAt = now;
        return tx;
    }
}
