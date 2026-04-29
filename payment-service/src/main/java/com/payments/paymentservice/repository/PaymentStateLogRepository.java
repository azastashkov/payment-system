package com.payments.paymentservice.repository;

import com.payments.paymentservice.domain.PaymentStateLogEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentStateLogRepository extends JpaRepository<PaymentStateLogEntry, Long> {

    List<PaymentStateLogEntry> findByPaymentIdOrderByOccurredAtAsc(UUID paymentId);
}
