package com.payments.paymentservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "idempotency_keys")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdempotencyKeyEntry {

    @Id
    @Column(length = 128)
    private String key;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "payment_id")
    private UUID paymentId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> response;

    @Column(name = "status_code")
    private Integer statusCode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    public static IdempotencyKeyEntry of(String key, String requestHash, UUID paymentId,
                                         Map<String, Object> response, Integer statusCode) {
        Instant now = Instant.now();
        IdempotencyKeyEntry e = new IdempotencyKeyEntry();
        e.key = key;
        e.requestHash = requestHash;
        e.paymentId = paymentId;
        e.response = response;
        e.statusCode = statusCode;
        e.createdAt = now;
        e.expiresAt = now.plusSeconds(86400);
        return e;
    }
}
