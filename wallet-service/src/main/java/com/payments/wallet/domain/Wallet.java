package com.payments.wallet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wallets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Wallet {

    @Id
    @Column(name = "wallet_id")
    private UUID walletId;

    @Column(name = "merchant_id", nullable = false)
    private UUID merchantId;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static Wallet create(UUID merchantId, String currency) {
        Wallet w = new Wallet();
        w.walletId = UUID.randomUUID();
        w.merchantId = merchantId;
        w.currency = currency;
        w.balance = BigDecimal.ZERO;
        w.createdAt = Instant.now();
        w.updatedAt = Instant.now();
        return w;
    }

    public BigDecimal credit(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be > 0");
        }
        this.balance = this.balance.add(amount);
        this.updatedAt = Instant.now();
        return this.balance;
    }

    public BigDecimal debit(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be > 0");
        }
        if (this.balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException("balance " + balance + " < " + amount);
        }
        this.balance = this.balance.subtract(amount);
        this.updatedAt = Instant.now();
        return this.balance;
    }

    public static class InsufficientFundsException extends RuntimeException {
        public InsufficientFundsException(String msg) { super(msg); }
    }
}
