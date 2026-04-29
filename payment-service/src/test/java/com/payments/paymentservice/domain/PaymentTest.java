package com.payments.paymentservice.domain;

import com.payments.common.dto.PaymentType;
import com.payments.common.state.PaymentState;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentTest {

    @Test
    void newPaymentStartsInInitiatedState() {
        Payment p = Payment.create(UUID.randomUUID(), "key1", UUID.randomUUID(), UUID.randomUUID(),
                new BigDecimal("100.00"), "USD", PaymentType.PAY_IN);
        assertThat(p.getCurrentState()).isEqualTo(PaymentState.INITIATED);
    }

    @Test
    void canTransitionInitiatedToPending() {
        Payment p = Payment.create(UUID.randomUUID(), "key1", UUID.randomUUID(), UUID.randomUUID(),
                new BigDecimal("100.00"), "USD", PaymentType.PAY_IN);
        p.transitionTo(PaymentState.PENDING);
        assertThat(p.getCurrentState()).isEqualTo(PaymentState.PENDING);
    }

    @Test
    void rejectsInvalidTransition() {
        Payment p = Payment.create(UUID.randomUUID(), "key1", UUID.randomUUID(), UUID.randomUUID(),
                new BigDecimal("100.00"), "USD", PaymentType.PAY_IN);
        assertThatThrownBy(() -> p.transitionTo(PaymentState.COMPLETED))
                .isInstanceOf(IllegalStateException.class);
    }
}
