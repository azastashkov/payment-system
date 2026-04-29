package com.payments.reconciliation.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class PspAdminClient {

    private final RestClient client;

    public PspAdminClient(RestClient.Builder builder, @Value("${psp.base-url:http://localhost:8085}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listSince(Instant since) {
        return client.get()
                .uri(uriBuilder -> uriBuilder.path("/psp/admin/transactions").queryParam("since", since.toString()).build())
                .retrieve()
                .body(List.class);
    }
}
