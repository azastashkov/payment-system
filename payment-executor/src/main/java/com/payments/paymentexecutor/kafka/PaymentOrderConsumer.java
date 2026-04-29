package com.payments.paymentexecutor.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payments.common.dto.PaymentOrderMessage;
import com.payments.common.dto.PaymentResultMessage;
import com.payments.common.topic.Topics;
import com.payments.paymentexecutor.domain.ProcessedMessage;
import com.payments.paymentexecutor.repository.ProcessedMessageRepository;
import com.payments.paymentexecutor.service.ExecutorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
public class PaymentOrderConsumer {

    private final ObjectMapper objectMapper;
    private final ProcessedMessageRepository processed;
    private final ExecutorService executor;

    public PaymentOrderConsumer(ObjectMapper objectMapper,
                                ProcessedMessageRepository processed,
                                ExecutorService executor) {
        this.objectMapper = objectMapper;
        this.processed = processed;
        this.executor = executor;
    }

    @KafkaListener(topics = {Topics.PAYMENT_ORDERS, Topics.PAYMENT_ORDERS_RETRY},
            groupId = "payment-executor",
            containerFactory = "retryingListenerContainerFactory")
    @Transactional
    public void onOrder(@Payload String body,
                        @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                        @Header(KafkaHeaders.OFFSET) long offset) throws Exception {
        String messageId = topic + ":" + partition + ":" + offset;
        try {
            PaymentOrderMessage order = objectMapper.readValue(body, PaymentOrderMessage.class);
            try {
                processed.save(ProcessedMessage.of(messageId, topic, partition, offset,
                        order.paymentId(), order.orderId()));
            } catch (DataIntegrityViolationException dup) {
                log.debug("Duplicate order message {} — skipping", messageId);
                return;
            }
            executor.execute(order);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            log.error("Failed to parse order message: {}", e.getMessage());
            // poison pill: ack and skip — manually publish to DLQ as informational
            // (Skipping here because this should never happen with our producers)
        }
    }

    @KafkaListener(topics = Topics.PAYMENT_ORDERS_DLQ, groupId = "payment-executor-dlq")
    public void onDlq(@Payload String body,
                       @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                       @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                       @Header(KafkaHeaders.OFFSET) long offset) throws Exception {
        try {
            PaymentOrderMessage order = objectMapper.readValue(body, PaymentOrderMessage.class);
            log.warn("DLQ entry for orderId={} paymentId={} — emitting DEAD_LETTERED result",
                    order.orderId(), order.paymentId());
            executor.publishResult(order, PaymentResultMessage.Result.DEAD_LETTERED, null, "max retries exceeded");
        } catch (Exception e) {
            log.error("Failed to handle DLQ message: {}", e.getMessage());
        }
    }
}
