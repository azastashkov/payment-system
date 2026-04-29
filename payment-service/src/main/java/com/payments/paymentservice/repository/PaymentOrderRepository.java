package com.payments.paymentservice.repository;

import com.payments.paymentservice.domain.PaymentOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, UUID> {

    List<PaymentOrder> findByPaymentId(UUID paymentId);
}
