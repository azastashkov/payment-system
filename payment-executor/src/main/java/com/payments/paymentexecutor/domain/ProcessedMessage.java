package com.payments.paymentexecutor.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "processed_messages")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProcessedMessage {

    @Id
    @Column(name = "message_id", length = 128)
    private String messageId;

    @Column(nullable = false, length = 128)
    private String topic;

    @Column(nullable = false)
    private int partition;

    @Column(name = "kafka_offset", nullable = false)
    private long offset;

    @Column(name = "payment_id")
    private UUID paymentId;

    @Column(name = "order_id")
    private UUID orderId;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    public static ProcessedMessage of(String messageId, String topic, int partition, long offset,
                                       UUID paymentId, UUID orderId) {
        ProcessedMessage m = new ProcessedMessage();
        m.messageId = messageId;
        m.topic = topic;
        m.partition = partition;
        m.offset = offset;
        m.paymentId = paymentId;
        m.orderId = orderId;
        m.processedAt = Instant.now();
        return m;
    }
}
