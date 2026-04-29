package com.payments.loadclient;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(LoadClientProperties.class)
public class LoadClientApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoadClientApplication.class, args);
    }
}
