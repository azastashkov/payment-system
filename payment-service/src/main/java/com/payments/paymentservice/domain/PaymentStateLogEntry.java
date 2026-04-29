package com.payments.paymentservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "payment_state_log")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentStateLogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "order_id")
    private UUID orderId;

    @Column(nullable = false, length = 32)
    private String state;

    @Column(name = "previous_state", length = 32)
    private String previousState;

    @Column(length = 256)
    private String reason;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static PaymentStateLogEntry of(UUID paymentId, UUID orderId, String state, String previousState,
                                          String reason, Map<String, Object> metadata) {
        Instant now = Instant.now();
        PaymentStateLogEntry e = new PaymentStateLogEntry();
        e.paymentId = paymentId;
        e.orderId = orderId;
        e.state = state;
        e.previousState = previousState;
        e.reason = reason;
        e.metadata = metadata;
        e.occurredAt = now;
        e.createdAt = now;
        return e;
    }
}
