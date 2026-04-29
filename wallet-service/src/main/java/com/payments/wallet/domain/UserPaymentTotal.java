package com.payments.wallet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_payment_totals")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserPaymentTotal {

    @EmbeddedId
    private Pk pk;

    @Column(name = "total_paid_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalPaidAmount;

    @Column(name = "payment_count", nullable = false)
    private long paymentCount;

    @Column(name = "last_paid_at")
    private Instant lastPaidAt;

    public static UserPaymentTotal init(UUID userId, String currency) {
        UserPaymentTotal t = new UserPaymentTotal();
        t.pk = new Pk(userId, currency);
        t.totalPaidAmount = BigDecimal.ZERO;
        t.paymentCount = 0;
        return t;
    }

    public void add(BigDecimal amount) {
        this.totalPaidAmount = this.totalPaidAmount.add(amount);
        this.paymentCount++;
        this.lastPaidAt = Instant.now();
    }

    @Embeddable
    @Getter
    @NoArgsConstructor
    public static class Pk implements Serializable {
        @Column(name = "user_id")
        private UUID userId;

        @Column(name = "currency", length = 3)
        private String currency;

        public Pk(UUID userId, String currency) {
            this.userId = userId;
            this.currency = currency;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Pk other)) return false;
            return java.util.Objects.equals(userId, other.userId)
                && java.util.Objects.equals(currency, other.currency);
        }

        @Override
        public int hashCode() { return java.util.Objects.hash(userId, currency); }
    }
}
