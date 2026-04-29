package com.payments.common.state;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderStateTest {

    @Test
    void canRetryAndComeBack() {
        assertThat(OrderState.SUBMITTED_TO_PSP.canTransitionTo(OrderState.RETRYING)).isTrue();
        assertThat(OrderState.RETRYING.canTransitionTo(OrderState.SUBMITTED)).isTrue();
    }

    @Test
    void retryingTerminatesAtDeadLetter() {
        assertThat(OrderState.RETRYING.canTransitionTo(OrderState.DEAD_LETTERED)).isTrue();
        assertThat(OrderState.DEAD_LETTERED.isTerminal()).isTrue();
    }

    @Test
    void succeededCanBeRefunded() {
        assertThat(OrderState.SUCCEEDED.canTransitionTo(OrderState.REFUNDED)).isTrue();
    }

    @Test
    void cannotJumpFromCreatedToSucceeded() {
        assertThat(OrderState.CREATED.canTransitionTo(OrderState.SUCCEEDED)).isFalse();
    }
}
