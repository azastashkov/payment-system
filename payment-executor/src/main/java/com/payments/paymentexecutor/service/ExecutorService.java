package com.payments.paymentexecutor.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payments.common.dto.PaymentOrderMessage;
import com.payments.common.dto.PaymentResultMessage;
import com.payments.common.error.NonRetryableException;
import com.payments.common.topic.Topics;
import com.payments.paymentexecutor.domain.OrderAttempt;
import com.payments.paymentexecutor.psp.PspClient;
import com.payments.paymentexecutor.repository.OrderAttemptRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Slf4j
public class ExecutorService {

    private final PspClient pspClient;
    private final OrderAttemptRepository attemptRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final RetryClassifier retryClassifier;
    private final Counter pspSuccess;
    private final Counter pspFailure;
    private final Timer pspLatency;

    public ExecutorService(PspClient pspClient,
                            OrderAttemptRepository attemptRepository,
                            KafkaTemplate<String, String> kafkaTemplate,
                            ObjectMapper objectMapper,
                            RetryClassifier retryClassifier,
                            MeterRegistry meterRegistry) {
        this.pspClient = pspClient;
        this.attemptRepository = attemptRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.retryClassifier = retryClassifier;
        this.pspSuccess = Counter.builder("psp_calls_total").tag("result", "SUCCESS").register(meterRegistry);
        this.pspFailure = Counter.builder("psp_calls_total").tag("result", "FAILURE").register(meterRegistry);
        this.pspLatency = Timer.builder("psp_call_duration_seconds")
                .publishPercentileHistogram()
                .register(meterRegistry);
    }

    @Transactional
    public void execute(PaymentOrderMessage order) throws Exception {
        OrderAttempt attempt = attemptRepository.findByOrderId(order.orderId())
                .orElseGet(() -> OrderAttempt.fresh(order.orderId()));

        long start = System.nanoTime();
        try {
            String operation = order.type() == com.payments.common.dto.PaymentType.PAY_OUT ? "PAYOUT" : "CHARGE";
            PspClient.PspResponse response = pspClient.charge(
                    order.orderId(),
                    order.amount(),
                    order.currency(),
                    order.buyerId(),
                    order.sellerWalletAccountId(),
                    operation
            );
            attempt.record(null);
            attemptRepository.save(attempt);
            pspLatency.record(java.time.Duration.ofNanos(System.nanoTime() - start));

            PaymentResultMessage.Result result;
            if (response.isSuccess()) {
                pspSuccess.increment();
                result = PaymentResultMessage.Result.SUCCESS;
            } else {
                pspFailure.increment();
                result = PaymentResultMessage.Result.FAILURE;
            }
            publishResult(order, result, response.pspRefId(), response.failureReason());
        } catch (NonRetryableException nre) {
            log.warn("Non-retryable for order {}: {}", order.orderId(), nre.getMessage());
            attempt.record(nre.getMessage());
            attemptRepository.save(attempt);
            pspFailure.increment();
            pspLatency.record(java.time.Duration.ofNanos(System.nanoTime() - start));
            publishResult(order, PaymentResultMessage.Result.FAILURE, null, nre.getMessage());
        } catch (Exception e) {
            attempt.record(e.getMessage());
            attemptRepository.save(attempt);
            pspFailure.increment();
            pspLatency.record(java.time.Duration.ofNanos(System.nanoTime() - start));
            if (retryClassifier.isRetryable(e)) {
                log.info("Retryable failure for order {}: {}", order.orderId(), e.getMessage());
                throw e; // let Kafka error handler retry / route to DLQ
            } else {
                log.warn("Non-retryable for order {}: {}", order.orderId(), e.getMessage());
                publishResult(order, PaymentResultMessage.Result.FAILURE, null, e.getMessage());
            }
        }
    }

    public void publishResult(PaymentOrderMessage order, PaymentResultMessage.Result result,
                               String pspRefId, String failureReason) throws Exception {
        PaymentResultMessage msg = new PaymentResultMessage(
                order.orderId(),
                order.paymentId(),
                order.type(),
                order.buyerId(),
                order.sellerId(),
                order.sellerWalletAccountId(),
                order.amount(),
                order.currency(),
                result,
                pspRefId,
                failureReason,
                Instant.now()
        );
        String json = objectMapper.writeValueAsString(msg);
        kafkaTemplate.send(Topics.PAYMENT_RESULTS, order.paymentId().toString(), json).get();
    }
}
