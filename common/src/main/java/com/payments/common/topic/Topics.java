package com.payments.common.topic;

public final class Topics {

    private Topics() {}

    public static final String PAYMENT_EVENTS = "payment-events";
    public static final String PAYMENT_ORDERS = "payment-orders";
    public static final String PAYMENT_ORDERS_RETRY = "payment-orders-retry";
    public static final String PAYMENT_ORDERS_DLQ = "payment-orders-dlq";
    public static final String PAYMENT_RESULTS = "payment-results";
    public static final String PAYMENT_STATE_LOG = "payment-state-log";
    public static final String LEDGER_ENTRIES = "ledger-entries";
    public static final String WALLET_UPDATES = "wallet-updates";
    public static final String RECONCILIATION_REPORTS = "reconciliation-reports";

    public static final String HEADER_RETRY_ATTEMPT = "x-retry-attempt";
    public static final String HEADER_NOT_BEFORE = "x-not-before";
    public static final String HEADER_ORIGINAL_TOPIC = "x-original-topic";
    public static final String HEADER_IDEMPOTENCY_KEY = "x-idempotency-key";
}
