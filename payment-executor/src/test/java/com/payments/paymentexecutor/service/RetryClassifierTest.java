package com.payments.paymentexecutor.service;

import com.payments.common.error.NonRetryableException;
import com.payments.common.error.RetryableException;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;

class RetryClassifierTest {

    private final RetryClassifier classifier = new RetryClassifier();

    @Test
    void retryableExceptionIsRetryable() {
        assertThat(classifier.isRetryable(new RetryableException("boom"))).isTrue();
    }

    @Test
    void nonRetryableExceptionIsNot() {
        assertThat(classifier.isRetryable(new NonRetryableException("boom"))).isFalse();
    }

    @Test
    void networkErrorsAreRetryable() {
        assertThat(classifier.isRetryable(new SocketTimeoutException("t"))).isTrue();
        assertThat(classifier.isRetryable(new ConnectException("c"))).isTrue();
        assertThat(classifier.isRetryable(new ResourceAccessException("r"))).isTrue();
    }

    @Test
    void unknownExceptionsDefaultToNonRetryable() {
        assertThat(classifier.isRetryable(new IllegalArgumentException("bad"))).isFalse();
    }
}
