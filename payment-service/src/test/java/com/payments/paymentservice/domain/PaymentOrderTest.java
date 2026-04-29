package com.payments.paymentservice.domain;

import com.payments.common.state.OrderState;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentOrderTest {

    @Test
    void recordAttemptIncrementsCounter() {
        PaymentOrder order = PaymentOrder.create(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new BigDecimal("100.00"), "USD");
        order.recordAttempt();
        order.recordAttempt();
        assertThat(order.getAttemptCount()).isEqualTo(2);
    }

    @Test
    void rejectsInvalidStatusTransition() {
        PaymentOrder order = PaymentOrder.create(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new BigDecimal("100.00"), "USD");
        assertThatThrownBy(() -> order.transitionTo(OrderState.SUCCEEDED))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void allowsValidTransition() {
        PaymentOrder order = PaymentOrder.create(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new BigDecimal("100.00"), "USD");
        order.transitionTo(OrderState.SUBMITTED);
        order.transitionTo(OrderState.SUBMITTED_TO_PSP);
        order.transitionTo(OrderState.SUCCEEDED);
        assertThat(order.getStatus()).isEqualTo(OrderState.SUCCEEDED);
    }
}
