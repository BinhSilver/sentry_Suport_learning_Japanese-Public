package com.mycompany.sentry.service;

import com.mycompany.sentry.config.DailyConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
public class VideoCallService {

    @Autowired
    private DailyConfig config;

    private final RestTemplate restTemplate = new RestTemplate();

    public String generateDailyToken(String username, String password) {
        try {
            // Build request body for Daily.co meeting token
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("properties", Map.of(
                "room_name", "room_" + Instant.now().toEpochMilli(),
                "is_owner", true,
                "user_name", username,
                "enable_recording", false
            ));

            // Build headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + config.getApiKey());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Make API call to create meeting token
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                config.getApiUrl() + "/meeting-tokens",
                HttpMethod.POST,
                entity,
                new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {}
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                if (responseBody != null && responseBody.containsKey("token")) {
                    return (String) responseBody.get("token");
                }
            }

            return null;

        } catch (Exception e) {
            System.err.println("Error generating Daily token: " + e.getMessage());
            return null;
        }
    }

    public String createRoom(String roomName) {
        try {
            // Build request body for room creation
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("name", roomName);
            requestBody.put("properties", Map.of(
                "enable_recording", false,
                "max_participants", 10
            ));

            // Build headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + config.getApiKey());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Make API call to create room
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                config.getApiUrl() + "/rooms",
                HttpMethod.POST,
                entity,
                new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {}
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                if (responseBody != null && responseBody.containsKey("url")) {
                    return (String) responseBody.get("url");
                }
            }

            return null;

        } catch (Exception e) {
            System.err.println("Error creating room: " + e.getMessage());
            return null;
        }
    }
}
