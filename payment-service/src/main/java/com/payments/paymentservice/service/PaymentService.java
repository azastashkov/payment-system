package com.payments.paymentservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payments.common.dto.PaymentRequest;
import com.payments.common.dto.PaymentType;
import com.payments.common.idempotency.IdempotencyKey;
import com.payments.common.state.PaymentState;
import com.payments.common.topic.Topics;
import com.payments.paymentservice.domain.IdempotencyKeyEntry;
import com.payments.paymentservice.domain.OutboxRecord;
import com.payments.paymentservice.domain.Payment;
import com.payments.paymentservice.domain.PaymentOrder;
import com.payments.paymentservice.domain.PaymentStateLogEntry;
import com.payments.paymentservice.repository.IdempotencyKeyRepository;
import com.payments.paymentservice.repository.OutboxRepository;
import com.payments.paymentservice.repository.PaymentOrderRepository;
import com.payments.paymentservice.repository.PaymentRepository;
import com.payments.paymentservice.repository.PaymentStateLogRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentOrderRepository orderRepository;
    private final PaymentStateLogRepository stateLogRepository;
    private final IdempotencyKeyRepository idempotencyRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final Counter paymentsReceived;

    public PaymentService(PaymentRepository paymentRepository,
                          PaymentOrderRepository orderRepository,
                          PaymentStateLogRepository stateLogRepository,
                          IdempotencyKeyRepository idempotencyRepository,
                          OutboxRepository outboxRepository,
                          ObjectMapper objectMapper,
                          MeterRegistry meterRegistry) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.stateLogRepository = stateLogRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
        this.paymentsReceived = Counter.builder("payments_received_total").register(meterRegistry);
    }

    @Transactional
    public Payment submit(String idempotencyHeaderKey, PaymentRequest request) {
        paymentsReceived.increment();
        String requestHash = IdempotencyKey.hashRequest(serialize(request));

        Optional<IdempotencyKeyEntry> existing = idempotencyRepository.findById(idempotencyHeaderKey);
        if (existing.isPresent()) {
            IdempotencyKeyEntry hit = existing.get();
            if (!hit.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException("Idempotency-Key reused with different body");
            }
            return paymentRepository.findById(hit.getPaymentId())
                    .orElseThrow(() -> new IllegalStateException("Idempotent record without payment"));
        }

        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.create(
                paymentId,
                idempotencyHeaderKey,
                request.buyerId(),
                request.sellerId(),
                request.amount(),
                request.currency(),
                request.type()
        );
        payment = paymentRepository.save(payment);

        appendStateLog(paymentId, null, PaymentState.INITIATED, null, "payment created");

        // Create orders: if request has explicit splits, use them; otherwise a single order for the full amount
        List<PaymentOrder> orders;
        if (request.orders() != null && !request.orders().isEmpty()) {
            orders = request.orders().stream()
                    .map(split -> PaymentOrder.create(
                            UUID.randomUUID(),
                            paymentId,
                            split.sellerWalletAccountId(),
                            split.amount(),
                            request.currency()))
                    .toList();
            BigDecimal sum = orders.stream().map(PaymentOrder::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (sum.compareTo(request.amount()) != 0) {
                throw new IllegalArgumentException("order splits sum != payment amount");
            }
        } else {
            orders = List.of(PaymentOrder.create(
                    UUID.randomUUID(),
                    paymentId,
                    request.sellerId(), // default: seller's primary wallet account
                    request.amount(),
                    request.currency()));
        }
        orderRepository.saveAll(orders);

        // transition INITIATED -> PENDING after orders persisted
        payment.transitionTo(PaymentState.PENDING);
        payment = paymentRepository.save(payment);
        appendStateLog(paymentId, null, PaymentState.PENDING, PaymentState.INITIATED.name(), "orders created");

        // Outbox: enqueue one PaymentOrderMessage per order to topic payment-orders
        for (PaymentOrder order : orders) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("orderId", order.getOrderId().toString());
            payload.put("paymentId", paymentId.toString());
            payload.put("type", request.type().name());
            payload.put("buyerId", request.buyerId().toString());
            payload.put("sellerId", request.sellerId().toString());
            payload.put("sellerWalletAccountId", order.getSellerWalletAccountId().toString());
            payload.put("amount", order.getAmount());
            payload.put("currency", order.getCurrency());
            payload.put("attempt", 0);
            payload.put("occurredAt", java.time.Instant.now().toString());
            outboxRepository.save(OutboxRecord.of(
                    order.getOrderId(),
                    "PaymentOrder",
                    Topics.PAYMENT_ORDERS,
                    order.getOrderId().toString(),
                    payload,
                    Map.of("idempotency-key", order.getOrderId().toString())));
        }

        idempotencyRepository.save(IdempotencyKeyEntry.of(
                idempotencyHeaderKey, requestHash, paymentId,
                Map.of("paymentId", paymentId.toString()), 201));

        return payment;
    }

    @Transactional(readOnly = true)
    public Payment findById(UUID paymentId) {
        return paymentRepository.findById(paymentId).orElseThrow(() -> new PaymentNotFoundException(paymentId));
    }

    @Transactional(readOnly = true)
    public List<PaymentStateLogEntry> findEvents(UUID paymentId) {
        return stateLogRepository.findByPaymentIdOrderByOccurredAtAsc(paymentId);
    }

    @Transactional(readOnly = true)
    public List<PaymentOrder> findOrders(UUID paymentId) {
        return orderRepository.findByPaymentId(paymentId);
    }

    public void appendStateLog(UUID paymentId, UUID orderId, PaymentState state, String previousState, String reason) {
        Map<String, Object> meta = Map.of();
        stateLogRepository.save(PaymentStateLogEntry.of(
                paymentId, orderId, state.name(), previousState, reason, meta));
    }

    public void appendOrderStateLog(UUID paymentId, UUID orderId, com.payments.common.state.OrderState state,
                                     String previousState, String reason) {
        stateLogRepository.save(PaymentStateLogEntry.of(
                paymentId, orderId, state.name(), previousState, reason, Map.of()));
    }

    private String serialize(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static class IdempotencyConflictException extends RuntimeException {
        public IdempotencyConflictException(String msg) { super(msg); }
    }

    public static class PaymentNotFoundException extends RuntimeException {
        public PaymentNotFoundException(UUID id) { super("Payment not found: " + id); }
    }

    public static PaymentType requireType(PaymentType type) {
        if (type == null) throw new IllegalArgumentException("type required");
        return type;
    }
}
