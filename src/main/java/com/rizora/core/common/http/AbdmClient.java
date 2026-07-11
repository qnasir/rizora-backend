package com.rizora.core.common.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.config.properties.AbdmProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@RequiredArgsConstructor
public class AbdmClient {

    private final WebClient webClient;
    private final AbdmProperties abdmProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ResponseEntity<?> post(String endpoint, Object body) {

        return webClient.post()
                .uri(abdmProperties.getBaseUrl() + endpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchangeToMono(response ->
                        response.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .map(responseBody -> {
                                    if (responseBody.isBlank()) {
                                        return ResponseEntity
                                                .status(response.statusCode())
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .build();
                                    }

                                    try {
                                        Object parsedBody = objectMapper.readValue(responseBody, Object.class);
                                        return ResponseEntity
                                                .status(response.statusCode())
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .body(parsedBody);
                                    } catch (JsonProcessingException ex) {
                                        return ResponseEntity
                                                .status(response.statusCode())
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .body(responseBody);
                                    }
                                })
                )
                .block();
    }
}