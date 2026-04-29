package com.payments.pspmock.api;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.util.UUID;

public record PspChargeRequest(
        @NotNull UUID externalRefId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @NotBlank @Pattern(regexp = "^[A-Z]{3}$") String currency,
        @NotNull UUID sourceAccountId,
        @NotNull UUID destinationAccountId
) {
    @JsonCreator
    public PspChargeRequest(
            @JsonProperty("externalRefId") UUID externalRefId,
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("currency") String currency,
            @JsonProperty("sourceAccountId") UUID sourceAccountId,
            @JsonProperty("destinationAccountId") UUID destinationAccountId) {
        this.externalRefId = externalRefId;
        this.amount = amount;
        this.currency = currency;
        this.sourceAccountId = sourceAccountId;
        this.destinationAccountId = destinationAccountId;
    }
}
