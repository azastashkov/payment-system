package com.payments.common.state;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum OrderState {
    CREATED,
    SUBMITTED,
    SUBMITTED_TO_PSP,
    SUCCEEDED,
    FAILED,
    RETRYING,
    DEAD_LETTERED,
    REFUNDED;

    private static final Map<OrderState, Set<OrderState>> TRANSITIONS;

    static {
        TRANSITIONS = new EnumMap<>(OrderState.class);
        TRANSITIONS.put(CREATED, EnumSet.of(SUBMITTED, SUBMITTED_TO_PSP, SUCCEEDED, FAILED, RETRYING, DEAD_LETTERED));
        TRANSITIONS.put(SUBMITTED, EnumSet.of(SUBMITTED_TO_PSP, SUCCEEDED, FAILED, RETRYING, DEAD_LETTERED));
        TRANSITIONS.put(SUBMITTED_TO_PSP, EnumSet.of(SUCCEEDED, FAILED, RETRYING, DEAD_LETTERED));
        TRANSITIONS.put(SUCCEEDED, EnumSet.of(REFUNDED));
        TRANSITIONS.put(FAILED, EnumSet.noneOf(OrderState.class));
        TRANSITIONS.put(RETRYING, EnumSet.of(SUBMITTED, DEAD_LETTERED));
        TRANSITIONS.put(DEAD_LETTERED, EnumSet.noneOf(OrderState.class));
        TRANSITIONS.put(REFUNDED, EnumSet.noneOf(OrderState.class));
    }

    public boolean canTransitionTo(OrderState target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }
}
