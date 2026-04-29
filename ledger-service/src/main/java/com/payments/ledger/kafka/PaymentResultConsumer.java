package com.payments.ledger.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payments.common.dto.PaymentResultMessage;
import com.payments.common.topic.Topics;
import com.payments.ledger.domain.ProcessedMessage;
import com.payments.ledger.repository.ProcessedMessageRepository;
import com.payments.ledger.service.LedgerService;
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
public class PaymentResultConsumer {

    private final ObjectMapper objectMapper;
    private final ProcessedMessageRepository processed;
    private final LedgerService ledger;

    public PaymentResultConsumer(ObjectMapper objectMapper,
                                  ProcessedMessageRepository processed,
                                  LedgerService ledger) {
        this.objectMapper = objectMapper;
        this.processed = processed;
        this.ledger = ledger;
    }

    @KafkaListener(topics = Topics.PAYMENT_RESULTS, groupId = "ledger-service")
    @Transactional
    public void onResult(@Payload String body,
                         @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                         @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                         @Header(KafkaHeaders.OFFSET) long offset) throws Exception {
        String messageId = topic + ":" + partition + ":" + offset;

        PaymentResultMessage msg = objectMapper.readValue(body, PaymentResultMessage.class);

        try {
            processed.save(ProcessedMessage.of(messageId, topic, partition, offset,
                    msg.paymentId(), msg.orderId()));
        } catch (DataIntegrityViolationException dup) {
            log.debug("Duplicate result message {} — skipping", messageId);
            return;
        }

        if (msg.result() == PaymentResultMessage.Result.SUCCESS) {
            ledger.recordSuccess(msg);
        } else {
            log.debug("Skipping non-success ledger entry for orderId={} result={}", msg.orderId(), msg.result());
        }
    }
}
