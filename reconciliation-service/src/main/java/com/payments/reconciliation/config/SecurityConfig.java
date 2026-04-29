package com.payments.reconciliation.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
public class SecurityConfig {

    @Value("${security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    @Profile("!test")
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(new AntPathRequestMatcher("/actuator/health/**")).permitAll();
                    auth.requestMatchers(new AntPathRequestMatcher("/actuator/prometheus")).permitAll();
                    auth.requestMatchers(new AntPathRequestMatcher("/actuator/info")).permitAll();
                    if (securityEnabled) {
                        auth.requestMatchers(new AntPathRequestMatcher("/api/v1/**")).authenticated();
                    } else {
                        auth.anyRequest().permitAll();
                    }
                    auth.anyRequest().authenticated();
                });
        if (securityEnabled) {
            http.oauth2ResourceServer(oauth -> oauth.jwt(jwt -> {}));
        }
        return http.build();
    }
}
