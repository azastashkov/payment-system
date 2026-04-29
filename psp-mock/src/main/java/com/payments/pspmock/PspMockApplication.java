package com.payments.pspmock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PspMockApplication {

    public static void main(String[] args) {
        SpringApplication.run(PspMockApplication.class, args);
    }
}
