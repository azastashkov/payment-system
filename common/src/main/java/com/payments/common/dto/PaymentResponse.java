package com.payments.common.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.payments.common.state.PaymentState;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID paymentId,
        UUID buyerId,
        UUID sellerId,
        BigDecimal amount,
        String currency,
        PaymentType type,
        PaymentState state,
        Instant createdAt,
        Instant updatedAt
) {
    @JsonCreator
    public PaymentResponse(
            @JsonProperty("paymentId") UUID paymentId,
            @JsonProperty("buyerId") UUID buyerId,
            @JsonProperty("sellerId") UUID sellerId,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("currency") String currency,
            @JsonProperty("type") PaymentType type,
            @JsonProperty("state") PaymentState state,
            @JsonProperty("createdAt") Instant createdAt,
            @JsonProperty("updatedAt") Instant updatedAt) {
        this.paymentId = paymentId;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.amount = amount;
        this.currency = currency;
        this.type = type;
        this.state = state;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
