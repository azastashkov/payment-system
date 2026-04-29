package com.payments.paymentservice.api;

import com.payments.common.dto.PaymentRequest;
import com.payments.common.dto.PaymentResponse;
import com.payments.paymentservice.domain.Payment;
import com.payments.paymentservice.domain.PaymentOrder;
import com.payments.paymentservice.domain.PaymentStateLogEntry;
import com.payments.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping("/payments")
    public ResponseEntity<PaymentResponse> createPayment(@RequestHeader(name = "Idempotency-Key", required = true) String idempotencyKey,
                                                          @Valid @RequestBody PaymentRequest request) {
        Payment p = service.submit(idempotencyKey, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .header("Location", "/api/v1/payments/" + p.getPaymentId())
                .body(toResponse(p));
    }

    @PostMapping("/payouts")
    public ResponseEntity<PaymentResponse> createPayout(@RequestHeader(name = "Idempotency-Key", required = true) String idempotencyKey,
                                                         @Valid @RequestBody PaymentRequest request) {
        Payment p = service.submit(idempotencyKey, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .header("Location", "/api/v1/payouts/" + p.getPaymentId())
                .body(toResponse(p));
    }

    @GetMapping("/payments/{id}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(toResponse(service.findById(id)));
    }

    @GetMapping("/payments/{id}/events")
    public ResponseEntity<List<Map<String, Object>>> getEvents(@PathVariable("id") UUID id) {
        List<PaymentStateLogEntry> events = service.findEvents(id);
        return ResponseEntity.ok(events.stream()
                .<Map<String, Object>>map(e -> {
                    Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id", e.getId());
                    m.put("paymentId", e.getPaymentId());
                    m.put("orderId", e.getOrderId());
                    m.put("state", e.getState());
                    m.put("previousState", e.getPreviousState());
                    m.put("reason", e.getReason());
                    m.put("occurredAt", e.getOccurredAt());
                    return m;
                })
                .toList());
    }

    @GetMapping("/payments/{id}/orders")
    public ResponseEntity<List<Map<String, Object>>> getOrders(@PathVariable("id") UUID id) {
        List<PaymentOrder> orders = service.findOrders(id);
        return ResponseEntity.ok(orders.stream()
                .<Map<String, Object>>map(o -> {
                    Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("orderId", o.getOrderId());
                    m.put("amount", o.getAmount());
                    m.put("status", o.getStatus());
                    m.put("attemptCount", o.getAttemptCount());
                    m.put("pspReference", o.getPspReference());
                    m.put("lastError", o.getLastError());
                    return m;
                })
                .toList());
    }

    @ExceptionHandler(PaymentService.PaymentNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(PaymentService.PaymentNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(PaymentService.IdempotencyConflictException.class)
    public ResponseEntity<Map<String, String>> conflict(PaymentService.IdempotencyConflictException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
    }

    private static PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(
                p.getPaymentId(), p.getBuyerId(), p.getSellerId(),
                p.getAmount(), p.getCurrency(), p.getType(),
                p.getCurrentState(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
