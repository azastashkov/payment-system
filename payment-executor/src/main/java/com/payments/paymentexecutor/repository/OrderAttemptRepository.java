package com.payments.paymentexecutor.repository;

import com.payments.paymentexecutor.domain.OrderAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrderAttemptRepository extends JpaRepository<OrderAttempt, Long> {

    Optional<OrderAttempt> findByOrderId(UUID orderId);
}
