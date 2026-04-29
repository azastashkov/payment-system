package com.payments.pspmock.api;

import com.payments.pspmock.domain.PspStatus;
import com.payments.pspmock.domain.PspTransaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PspTransactionView(
        UUID pspRefId,
        UUID externalRefId,
        BigDecimal amount,
        String currency,
        String operation,
        PspStatus status,
        String failureReason,
        Instant createdAt
) {
    public static PspTransactionView from(PspTransaction tx) {
        return new PspTransactionView(
                tx.getPspRefId(),
                tx.getExternalRefId(),
                tx.getAmount(),
                tx.getCurrency(),
                tx.getOperation(),
                tx.getStatus(),
                tx.getFailureReason(),
                tx.getCreatedAt()
        );
    }
}
