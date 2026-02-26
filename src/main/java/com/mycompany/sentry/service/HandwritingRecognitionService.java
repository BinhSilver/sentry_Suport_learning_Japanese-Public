package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.HandwritingCandidateDTO;
import com.mycompany.sentry.dto.HandwritingRecognitionRequest;
import com.mycompany.sentry.dto.HandwritingRecognitionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.RequestEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Gọi dịch vụ Python kanjidraw để lấy gợi ý kanji từ nét vẽ.
 */
@Service
public class HandwritingRecognitionService {

    private static final Logger log = LoggerFactory.getLogger(HandwritingRecognitionService.class);

    private final RestTemplate restTemplate;
    private final URI endpoint;

    public HandwritingRecognitionService(
            RestTemplateBuilder builder,
            @Value("${handwriting.service.url:http://localhost:5001/recognize}") String endpointUrl) {

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) Duration.ofSeconds(2).toMillis());
        requestFactory.setReadTimeout((int) Duration.ofSeconds(5).toMillis());

        this.restTemplate = builder
                .requestFactory(() -> requestFactory)
                .build();
        this.endpoint = URI.create(endpointUrl);
    }

    public List<HandwritingCandidateDTO> recognize(HandwritingRecognitionRequest request) {
        try {
            RequestEntity<HandwritingRecognitionRequest> entity = RequestEntity
                    .post(endpoint)
                    .body(request);
            HandwritingRecognitionResponse response =
                    restTemplate.exchange(entity, HandwritingRecognitionResponse.class).getBody();

            return Optional.ofNullable(response)
                    .map(HandwritingRecognitionResponse::getCandidates)
                    .orElseGet(Collections::emptyList);
        } catch (RestClientException ex) {
            log.warn("Không thể gọi dịch vụ nhận dạng nét viết", ex);
            return Collections.emptyList();
        }
    }
}

