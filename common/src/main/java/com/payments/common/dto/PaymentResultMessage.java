package com.payments.common.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResultMessage(
        UUID orderId,
        UUID paymentId,
        PaymentType type,
        UUID buyerId,
        UUID sellerId,
        UUID sellerWalletAccountId,
        BigDecimal amount,
        String currency,
        Result result,
        String pspReference,
        String failureReason,
        Instant occurredAt
) {
    public enum Result { SUCCESS, FAILURE, DEAD_LETTERED }

    @JsonCreator
    public PaymentResultMessage(
            @JsonProperty("orderId") UUID orderId,
            @JsonProperty("paymentId") UUID paymentId,
            @JsonProperty("type") PaymentType type,
            @JsonProperty("buyerId") UUID buyerId,
            @JsonProperty("sellerId") UUID sellerId,
            @JsonProperty("sellerWalletAccountId") UUID sellerWalletAccountId,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("currency") String currency,
            @JsonProperty("result") Result result,
            @JsonProperty("pspReference") String pspReference,
            @JsonProperty("failureReason") String failureReason,
            @JsonProperty("occurredAt") Instant occurredAt) {
        this.orderId = orderId;
        this.paymentId = paymentId;
        this.type = type;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.sellerWalletAccountId = sellerWalletAccountId;
        this.amount = amount;
        this.currency = currency;
        this.result = result;
        this.pspReference = pspReference;
        this.failureReason = failureReason;
        this.occurredAt = occurredAt;
    }
}
