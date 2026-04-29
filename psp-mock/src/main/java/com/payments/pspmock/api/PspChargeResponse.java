package com.payments.pspmock.api;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.payments.pspmock.domain.PspStatus;

import java.util.UUID;

public record PspChargeResponse(
        UUID pspRefId,
        UUID externalRefId,
        PspStatus status,
        String failureReason,
        Integer simulatedDelayMs
) {
    @JsonCreator
    public PspChargeResponse(
            @JsonProperty("pspRefId") UUID pspRefId,
            @JsonProperty("externalRefId") UUID externalRefId,
            @JsonProperty("status") PspStatus status,
            @JsonProperty("failureReason") String failureReason,
            @JsonProperty("simulatedDelayMs") Integer simulatedDelayMs) {
        this.pspRefId = pspRefId;
        this.externalRefId = externalRefId;
        this.status = status;
        this.failureReason = failureReason;
        this.simulatedDelayMs = simulatedDelayMs;
    }
}
