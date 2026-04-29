package com.payments.wallet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wallet_transactions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"wallet_id", "payment_id", "type"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WalletTransaction {

    public enum Type { CREDIT, DEBIT, HOLD, RELEASE }

    @Id
    @Column(name = "tx_id")
    private UUID txId;

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Type type;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "running_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal runningBalance;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static WalletTransaction of(UUID walletId, UUID paymentId, Type type, BigDecimal amount, BigDecimal runningBalance) {
        WalletTransaction t = new WalletTransaction();
        t.txId = UUID.randomUUID();
        t.walletId = walletId;
        t.paymentId = paymentId;
        t.type = type;
        t.amount = amount;
        t.runningBalance = runningBalance;
        t.createdAt = Instant.now();
        return t;
    }
}
