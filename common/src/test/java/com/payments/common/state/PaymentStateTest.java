package com.payments.common.state;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentStateTest {

    @Test
    void initiatedCanProgressToPending() {
        assertThat(PaymentState.INITIATED.canTransitionTo(PaymentState.PENDING)).isTrue();
    }

    @Test
    void initiatedCannotJumpToCompleted() {
        assertThat(PaymentState.INITIATED.canTransitionTo(PaymentState.COMPLETED)).isFalse();
    }

    @Test
    void completedCanInitiateRefund() {
        assertThat(PaymentState.COMPLETED.canTransitionTo(PaymentState.REFUND_INITIATED)).isTrue();
    }

    @Test
    void terminalStatesAreTerminal() {
        assertThat(PaymentState.FAILED.isTerminal()).isTrue();
        assertThat(PaymentState.REFUNDED.isTerminal()).isTrue();
        assertThat(PaymentState.CANCELED.isTerminal()).isTrue();
    }

    @Test
    void inProgressCanFanOutToAllTerminalOutcomes() {
        assertThat(PaymentState.IN_PROGRESS.canTransitionTo(PaymentState.COMPLETED)).isTrue();
        assertThat(PaymentState.IN_PROGRESS.canTransitionTo(PaymentState.PARTIALLY_COMPLETED)).isTrue();
        assertThat(PaymentState.IN_PROGRESS.canTransitionTo(PaymentState.FAILED)).isTrue();
    }
}
