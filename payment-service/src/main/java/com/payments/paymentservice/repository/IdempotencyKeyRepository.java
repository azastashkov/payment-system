package com.payments.paymentservice.repository;

import com.payments.paymentservice.domain.IdempotencyKeyEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKeyEntry, String> {
}
