package com.payments.common.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PaymentRequest(
        @NotNull UUID buyerId,
        @NotNull UUID sellerId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @NotBlank @Pattern(regexp = "^[A-Z]{3}$") String currency,
        @NotNull PaymentType type,
        List<OrderSplit> orders
) {
    @JsonCreator
    public PaymentRequest(
            @JsonProperty("buyerId") UUID buyerId,
            @JsonProperty("sellerId") UUID sellerId,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("currency") String currency,
            @JsonProperty("type") PaymentType type,
            @JsonProperty("orders") List<OrderSplit> orders) {
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.amount = amount;
        this.currency = currency;
        this.type = type;
        this.orders = orders == null ? List.of() : List.copyOf(orders);
    }

    public record OrderSplit(
            UUID sellerWalletAccountId,
            BigDecimal amount
    ) {
        @JsonCreator
        public OrderSplit(
                @JsonProperty("sellerWalletAccountId") UUID sellerWalletAccountId,
                @JsonProperty("amount") BigDecimal amount) {
            this.sellerWalletAccountId = sellerWalletAccountId;
            this.amount = amount;
        }
    }
}
