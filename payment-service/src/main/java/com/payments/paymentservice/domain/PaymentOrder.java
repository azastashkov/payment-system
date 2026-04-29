package com.payments.paymentservice.domain;

import com.payments.common.state.OrderState;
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
@Table(name = "payment_orders")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentOrder {

    @Id
    @Column(name = "order_id")
    private UUID orderId;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "seller_wallet_account_id", nullable = false)
    private UUID sellerWalletAccountId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OrderState status;

    @Column(name = "psp_reference", length = 128, unique = true)
    private String pspReference;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static PaymentOrder create(UUID orderId, UUID paymentId, UUID sellerWalletAccountId,
                                      BigDecimal amount, String currency) {
        Instant now = Instant.now();
        PaymentOrder o = new PaymentOrder();
        o.orderId = orderId;
        o.paymentId = paymentId;
        o.sellerWalletAccountId = sellerWalletAccountId;
        o.amount = amount;
        o.currency = currency;
        o.status = OrderState.CREATED;
        o.attemptCount = 0;
        o.createdAt = now;
        o.updatedAt = now;
        return o;
    }

    public void transitionTo(OrderState target) {
        if (!this.status.canTransitionTo(target)) {
            throw new IllegalStateException("Invalid order transition " + this.status + " → " + target);
        }
        this.status = target;
        this.updatedAt = Instant.now();
    }

    public void recordAttempt() {
        this.attemptCount++;
        this.updatedAt = Instant.now();
    }
}
