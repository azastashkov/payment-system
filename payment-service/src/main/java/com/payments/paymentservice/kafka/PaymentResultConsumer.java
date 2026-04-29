package com.payments.paymentservice.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payments.common.dto.PaymentResultMessage;
import com.payments.common.state.OrderState;
import com.payments.common.state.PaymentState;
import com.payments.common.topic.Topics;
import com.payments.paymentservice.domain.Payment;
import com.payments.paymentservice.domain.PaymentOrder;
import com.payments.paymentservice.domain.ProcessedMessage;
import com.payments.paymentservice.repository.PaymentOrderRepository;
import com.payments.paymentservice.repository.PaymentRepository;
import com.payments.paymentservice.repository.ProcessedMessageRepository;
import com.payments.paymentservice.service.PaymentService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Component
@Slf4j
public class PaymentResultConsumer {

    private final ObjectMapper objectMapper;
    private final PaymentRepository paymentRepository;
    private final PaymentOrderRepository orderRepository;
    private final ProcessedMessageRepository processedRepository;
    private final PaymentService paymentService;
    private final Counter completedSuccess;
    private final Counter completedFailure;

    public PaymentResultConsumer(ObjectMapper objectMapper,
                                  PaymentRepository paymentRepository,
                                  PaymentOrderRepository orderRepository,
                                  ProcessedMessageRepository processedRepository,
                                  PaymentService paymentService,
                                  MeterRegistry meterRegistry) {
        this.objectMapper = objectMapper;
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.processedRepository = processedRepository;
        this.paymentService = paymentService;
        this.completedSuccess = Counter.builder("payments_completed_total").tag("result", "SUCCESS").register(meterRegistry);
        this.completedFailure = Counter.builder("payments_completed_total").tag("result", "FAILURE").register(meterRegistry);
    }

    @KafkaListener(topics = Topics.PAYMENT_RESULTS, groupId = "payment-service")
    @Transactional
    public void onResult(@Payload String body,
                         @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                         @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                         @Header(KafkaHeaders.OFFSET) long offset) throws Exception {
        String messageId = topic + ":" + partition + ":" + offset;
        try {
            processedRepository.save(ProcessedMessage.of(messageId, topic, partition, offset, null, null));
        } catch (DataIntegrityViolationException dup) {
            log.debug("Duplicate result message {} — skipping", messageId);
            return;
        }

        PaymentResultMessage msg = objectMapper.readValue(body, PaymentResultMessage.class);
        UUID paymentId = msg.paymentId();
        UUID orderId = msg.orderId();
        Payment payment = paymentRepository.findById(paymentId).orElse(null);
        if (payment == null) {
            log.warn("Result for unknown paymentId={} — skipping", paymentId);
            return;
        }

        // Update order state
        PaymentOrder order = orderRepository.findById(orderId).orElse(null);
        if (order != null) {
            OrderState target = switch (msg.result()) {
                case SUCCESS -> OrderState.SUCCEEDED;
                case FAILURE -> OrderState.FAILED;
                case DEAD_LETTERED -> OrderState.DEAD_LETTERED;
            };
            if (order.getStatus() != target && order.getStatus().canTransitionTo(target)) {
                String prev = order.getStatus().name();
                order.transitionTo(target);
                if (msg.pspReference() != null) {
                    order.setPspReference(msg.pspReference());
                }
                if (msg.failureReason() != null) {
                    order.setLastError(msg.failureReason());
                }
                orderRepository.save(order);
                paymentService.appendOrderStateLog(paymentId, orderId, target, prev, msg.failureReason());
            }
        }

        // Recompute payment aggregate state
        List<PaymentOrder> orders = orderRepository.findByPaymentId(paymentId);
        long total = orders.size();
        long succeeded = orders.stream().filter(o -> o.getStatus() == OrderState.SUCCEEDED).count();
        long failed = orders.stream().filter(o -> o.getStatus() == OrderState.FAILED || o.getStatus() == OrderState.DEAD_LETTERED).count();

        // Move PENDING -> IN_PROGRESS on first signal
        if (payment.getCurrentState() == PaymentState.PENDING) {
            String prev = payment.getCurrentState().name();
            payment.transitionTo(PaymentState.IN_PROGRESS);
            paymentService.appendStateLog(paymentId, null, PaymentState.IN_PROGRESS, prev, "first order outcome received");
        }

        if (total == succeeded) {
            String prev = payment.getCurrentState().name();
            if (payment.getCurrentState().canTransitionTo(PaymentState.COMPLETED)) {
                payment.transitionTo(PaymentState.COMPLETED);
                paymentService.appendStateLog(paymentId, null, PaymentState.COMPLETED, prev, "all orders succeeded");
                completedSuccess.increment();
            }
        } else if (total == failed) {
            String prev = payment.getCurrentState().name();
            if (payment.getCurrentState().canTransitionTo(PaymentState.FAILED)) {
                payment.transitionTo(PaymentState.FAILED);
                paymentService.appendStateLog(paymentId, null, PaymentState.FAILED, prev, "all orders failed");
                completedFailure.increment();
            }
        } else if (succeeded + failed == total && succeeded > 0) {
            String prev = payment.getCurrentState().name();
            if (payment.getCurrentState().canTransitionTo(PaymentState.PARTIALLY_COMPLETED)) {
                payment.transitionTo(PaymentState.PARTIALLY_COMPLETED);
                paymentService.appendStateLog(paymentId, null, PaymentState.PARTIALLY_COMPLETED, prev, "mixed outcomes");
                completedFailure.increment();
            }
        }
        paymentRepository.save(payment);
    }
}
