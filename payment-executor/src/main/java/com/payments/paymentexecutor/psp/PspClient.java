package com.payments.paymentexecutor.psp;

import com.payments.common.error.NonRetryableException;
import com.payments.common.error.RetryableException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Component
public class PspClient {

    private final RestClient client;

    public PspClient(RestClient.Builder builder, @Value("${psp.base-url:http://localhost:8085}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    @CircuitBreaker(name = "psp", fallbackMethod = "chargeFallback")
    public PspResponse charge(UUID orderId, BigDecimal amount, String currency,
                              UUID sourceAccount, UUID destAccount, String operation) {
        String path = operation.equals("PAYOUT") ? "/psp/payout" : "/psp/charge";
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> body = client.post()
                    .uri(path)
                    .body(Map.of(
                            "externalRefId", orderId.toString(),
                            "amount", amount,
                            "currency", currency,
                            "sourceAccountId", sourceAccount.toString(),
                            "destinationAccountId", destAccount.toString()
                    ))
                    .retrieve()
                    .body(Map.class);
            return parse(body, HttpStatus.OK);
        } catch (HttpClientErrorException e) {
            // 4xx — non-retryable
            HttpStatusCode status = e.getStatusCode();
            if (status == HttpStatus.PAYMENT_REQUIRED) {
                // PSP simulated decline — failure
                Map<String, Object> body = e.getResponseBodyAs(Map.class);
                return parse(body, (HttpStatus) status);
            }
            throw new NonRetryableException("PSP rejected: " + e.getStatusCode() + " " + e.getMessage(), e);
        } catch (HttpServerErrorException e) {
            throw new RetryableException("PSP 5xx: " + e.getStatusCode(), e);
        } catch (ResourceAccessException e) {
            throw new RetryableException("PSP unreachable: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unused")
    private PspResponse chargeFallback(UUID orderId, BigDecimal amount, String currency,
                                        UUID sourceAccount, UUID destAccount, String operation, Throwable t) {
        // Circuit open: surface as retryable
        throw new RetryableException("PSP circuit open: " + t.getMessage(), t);
    }

    private static PspResponse parse(Map<String, Object> body, HttpStatus status) {
        if (body == null) {
            return new PspResponse(null, null, "UNKNOWN", "empty response");
        }
        Object pspRefId = body.get("pspRefId");
        Object externalRefId = body.get("externalRefId");
        Object pspStatus = body.get("status");
        Object failureReason = body.get("failureReason");
        return new PspResponse(
                pspRefId == null ? null : pspRefId.toString(),
                externalRefId == null ? null : externalRefId.toString(),
                pspStatus == null ? "UNKNOWN" : pspStatus.toString(),
                failureReason == null ? null : failureReason.toString()
        );
    }

    public record PspResponse(String pspRefId, String externalRefId, String status, String failureReason) {
        public boolean isSuccess() { return "SUCCESS".equals(status); }
        public boolean isFailure() { return "FAILED".equals(status); }
    }
}
