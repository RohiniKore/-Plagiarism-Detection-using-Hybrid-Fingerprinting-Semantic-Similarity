package com.plagiarism.detector.service;

import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Talks to the semantic service's /ai-detect endpoint, which runs a real
 * trained classifier (RoBERTa fine-tuned on the HC3 human-vs-ChatGPT
 * dataset) rather than a hand-rolled heuristic. A longer timeout than the
 * similarity client because the first call after service startup loads the
 * ~500MB model.
 */
@Service
public class AiDetectionClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    private final WebClient webClient;

    public AiDetectionClient(WebClient semanticServiceWebClient) {
        this.webClient = semanticServiceWebClient;
    }

    /** Empty if the classifier is unreachable or errors -- callers should fall back to a heuristic. */
    public Optional<Double> detect(String text) {
        try {
            AiDetectResponse response = webClient.post()
                    .uri("/ai-detect")
                    .bodyValue(Map.of("text", text))
                    .retrieve()
                    .bodyToMono(AiDetectResponse.class)
                    .timeout(TIMEOUT)
                    .block();
            return response == null ? Optional.empty() : Optional.of(response.aiProbability());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    private record AiDetectResponse(double aiProbability, String label) {
    }
}
