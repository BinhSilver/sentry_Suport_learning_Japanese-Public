package com.mycompany.sentry.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DailyConfig {

    @Value("${daily.api.key}")
    private String apiKey;

    @Value("${daily.api.url}")
    private String apiUrl;

    @Value("${daily.domain}")
    private String domain;

    // Getters
    public String getApiKey() { return apiKey; }
    public String getApiUrl() { return apiUrl; }
    public String getDomain() { return domain; }
}
