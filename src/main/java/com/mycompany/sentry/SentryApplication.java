package com.mycompany.sentry;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.mycompany.sentry")
@EntityScan(basePackages = "com.mycompany.sentry.entity")
@EnableJpaRepositories(basePackages = "com.mycompany.sentry.repository")
@EnableScheduling
public class SentryApplication {
    public static void main(String[] args) {
        // Tắt reload và ép tên app về chuẩn "Sentry"
        System.setProperty("spring.devtools.restart.enabled", "false");
        System.setProperty("spring.application.name", "Sentry");

        SpringApplication.run(SentryApplication.class, args);
    }
}
