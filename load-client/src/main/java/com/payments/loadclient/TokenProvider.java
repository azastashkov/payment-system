package com.payments.loadclient;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Map;

@Component
@Slf4j
public class TokenProvider {

    private final LoadClientProperties props;
    private final RestClient client;

    private volatile String token;
    private volatile Instant expiresAt = Instant.EPOCH;

    public TokenProvider(LoadClientProperties props, RestClient.Builder builder) {
        this.props = props;
        this.client = builder.build();
    }

    public synchronized String token() {
        if (props.oauthTokenUrl() == null || props.oauthTokenUrl().isBlank()) {
            return null;
        }
        if (token != null && Instant.now().isBefore(expiresAt.minusSeconds(30))) {
            return token;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", props.oauthClientId());
        form.add("client_secret", props.oauthClientSecret());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> body = client.post()
                    .uri(props.oauthTokenUrl())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            if (body == null || body.get("access_token") == null) {
                throw new IllegalStateException("no access_token in response");
            }
            token = body.get("access_token").toString();
            int expiresIn = body.get("expires_in") instanceof Number n ? n.intValue() : 60;
            expiresAt = Instant.now().plusSeconds(expiresIn);
            return token;
        } catch (Exception e) {
            log.error("Failed to fetch OAuth token: {}", e.getMessage());
            throw e;
        }
    }
}
