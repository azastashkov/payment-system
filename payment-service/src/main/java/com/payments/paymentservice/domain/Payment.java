package com.payments.paymentservice.domain;

import com.payments.common.dto.PaymentType;
import com.payments.common.state.PaymentState;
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
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

    @Id
    @Column(name = "payment_id")
    private UUID paymentId;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 128)
    private String idempotencyKey;

    @Column(name = "buyer_id", nullable = false)
    private UUID buyerId;

    @Column(name = "seller_id", nullable = false)
    private UUID sellerId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaymentType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_state", nullable = false, length = 32)
    private PaymentState currentState;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static Payment create(UUID paymentId, String idempotencyKey, UUID buyerId, UUID sellerId,
                                 BigDecimal amount, String currency, PaymentType type) {
        Instant now = Instant.now();
        Payment p = new Payment();
        p.paymentId = paymentId;
        p.idempotencyKey = idempotencyKey;
        p.buyerId = buyerId;
        p.sellerId = sellerId;
        p.amount = amount;
        p.currency = currency;
        p.type = type;
        p.currentState = PaymentState.INITIATED;
        p.createdAt = now;
        p.updatedAt = now;
        return p;
    }

    public void transitionTo(PaymentState target) {
        if (!this.currentState.canTransitionTo(target)) {
            throw new IllegalStateException("Invalid transition " + this.currentState + " → " + target);
        }
        this.currentState = target;
        this.updatedAt = Instant.now();
    }
}
