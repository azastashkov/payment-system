package com.payments.common.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentOrderMessage(
        UUID orderId,
        UUID paymentId,
        PaymentType type,
        UUID buyerId,
        UUID sellerId,
        UUID sellerWalletAccountId,
        BigDecimal amount,
        String currency,
        int attempt,
        Instant occurredAt
) {
    @JsonCreator
    public PaymentOrderMessage(
            @JsonProperty("orderId") UUID orderId,
            @JsonProperty("paymentId") UUID paymentId,
            @JsonProperty("type") PaymentType type,
            @JsonProperty("buyerId") UUID buyerId,
            @JsonProperty("sellerId") UUID sellerId,
            @JsonProperty("sellerWalletAccountId") UUID sellerWalletAccountId,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("currency") String currency,
            @JsonProperty("attempt") int attempt,
            @JsonProperty("occurredAt") Instant occurredAt) {
        this.orderId = orderId;
        this.paymentId = paymentId;
        this.type = type;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.sellerWalletAccountId = sellerWalletAccountId;
        this.amount = amount;
        this.currency = currency;
        this.attempt = attempt;
        this.occurredAt = occurredAt;
    }
}
