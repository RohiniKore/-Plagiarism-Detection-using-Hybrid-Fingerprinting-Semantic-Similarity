package com.plagiarism.detector.service;

import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.plagiarism.detector.dto.SemanticResult;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Talks to the Python semantic-similarity microservice (sentence-transformer
 * embeddings + cosine similarity), which implements the half of the hybrid
 * score that Winnowing's lexical fingerprints cannot -- catching paraphrased
 * plagiarism.
 */
@Service
public class SemanticSimilarityClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final WebClient webClient;

    public SemanticSimilarityClient(WebClient semanticServiceWebClient) {
        this.webClient = semanticServiceWebClient;
    }

    public SemanticResult compare(List<String> sentencesA, List<String> sentencesB) {
        if (sentencesA.isEmpty() || sentencesB.isEmpty()) {
            return SemanticResult.unavailable();
        }

        try {
            return webClient.post()
                    .uri("/similarity")
                    .bodyValue(Map.of("sentences_a", sentencesA, "sentences_b", sentencesB))
                    .retrieve()
                    .bodyToMono(SemanticApiResponse.class)
                    .map(SemanticApiResponse::toDomain)
                    .timeout(TIMEOUT)
                    .block();
        } catch (Exception e) {
            throw new SemanticServiceException(
                    "Semantic similarity service is unreachable at " + webClient.toString(), e);
        }
    }

    /** Mirrors the Python service's SimilarityResponse JSON shape (snake_case). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    private record SemanticApiResponse(
            double semanticScore,
            double aToBScore,
            double bToAScore,
            List<TopMatch> topMatches
    ) {
        @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
        record TopMatch(
                String sentenceA,
                String bestMatchB,
                double similarity,
                double lexicalOverlap,
                String matchType,
                int sentenceAIndex,
                int sentenceBIndex
        ) {
        }

        SemanticResult toDomain() {
            List<SemanticResult.SentenceMatch> matches = topMatches == null
                    ? List.of()
                    : topMatches.stream()
                    .map(m -> new SemanticResult.SentenceMatch(
                            m.sentenceA(), m.bestMatchB(), m.similarity(), m.lexicalOverlap(),
                            m.matchType(), m.sentenceAIndex(), m.sentenceBIndex(), false))
                    .toList();
            return new SemanticResult(semanticScore, aToBScore, bToAScore, matches);
        }
    }
}
