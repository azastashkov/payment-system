package com.payments.paymentexecutor.service;

import com.payments.common.error.NonRetryableException;
import com.payments.common.error.RetryableException;
import org.springframework.stereotype.Component;

@Component
public class RetryClassifier {

    public boolean isRetryable(Throwable t) {
        if (t instanceof NonRetryableException) return false;
        if (t instanceof RetryableException) return true;
        // Network / IO problems — retryable
        if (t instanceof java.net.SocketTimeoutException) return true;
        if (t instanceof java.net.ConnectException) return true;
        if (t instanceof org.springframework.web.client.ResourceAccessException) return true;
        // Default: don't retry
        return false;
    }
}
