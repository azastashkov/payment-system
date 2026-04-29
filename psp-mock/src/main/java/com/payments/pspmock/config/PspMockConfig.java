package com.payments.pspmock.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PspBehaviorProperties.class)
public class PspMockConfig {
}
