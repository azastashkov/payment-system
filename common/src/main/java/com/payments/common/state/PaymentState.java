package com.payments.common.state;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum PaymentState {
    INITIATED,
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    PARTIALLY_COMPLETED,
    FAILED,
    REFUND_INITIATED,
    REFUNDED,
    CANCELED;

    private static final Map<PaymentState, Set<PaymentState>> TRANSITIONS;

    static {
        TRANSITIONS = new EnumMap<>(PaymentState.class);
        TRANSITIONS.put(INITIATED, EnumSet.of(PENDING, CANCELED, FAILED));
        TRANSITIONS.put(PENDING, EnumSet.of(IN_PROGRESS, CANCELED, FAILED));
        TRANSITIONS.put(IN_PROGRESS, EnumSet.of(COMPLETED, PARTIALLY_COMPLETED, FAILED));
        TRANSITIONS.put(COMPLETED, EnumSet.of(REFUND_INITIATED));
        TRANSITIONS.put(PARTIALLY_COMPLETED, EnumSet.of(REFUND_INITIATED));
        TRANSITIONS.put(FAILED, EnumSet.noneOf(PaymentState.class));
        TRANSITIONS.put(REFUND_INITIATED, EnumSet.of(REFUNDED, FAILED));
        TRANSITIONS.put(REFUNDED, EnumSet.noneOf(PaymentState.class));
        TRANSITIONS.put(CANCELED, EnumSet.noneOf(PaymentState.class));
    }

    public boolean canTransitionTo(PaymentState target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }
}
