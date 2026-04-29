package com.payments.paymentservice.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payments.paymentservice.domain.OutboxRecord;
import com.payments.paymentservice.repository.OutboxRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Component
@Slf4j
public class OutboxPoller {

    private final OutboxRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final AtomicLong pendingGauge = new AtomicLong(0);

    public OutboxPoller(OutboxRepository repository,
                        KafkaTemplate<String, String> kafkaTemplate,
                        ObjectMapper objectMapper,
                        MeterRegistry meterRegistry) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        Gauge.builder("outbox_pending_size", pendingGauge, AtomicLong::get).register(meterRegistry);
    }

    @Scheduled(fixedDelayString = "${outbox.poll.delay-ms:200}")
    @Transactional
    public void poll() {
        List<OutboxRecord> batch = repository.findUnpublishedForUpdate(100);
        if (batch.isEmpty()) {
            pendingGauge.set(0);
            return;
        }
        for (OutboxRecord r : batch) {
            try {
                String json = objectMapper.writeValueAsString(r.getPayload());
                kafkaTemplate.send(r.getTopic(), r.getPartitionKey(), json).get();
                r.markPublished();
                repository.save(r);
            } catch (JsonProcessingException e) {
                log.error("Failed to serialize outbox payload id={}", r.getId(), e);
            } catch (Exception e) {
                log.warn("Failed to publish outbox id={} topic={}: {}", r.getId(), r.getTopic(), e.getMessage());
                // leave unpublished — will retry next tick
            }
        }
        pendingGauge.set(batch.size());
    }
}
