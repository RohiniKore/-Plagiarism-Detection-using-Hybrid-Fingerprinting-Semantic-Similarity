package com.plagiarism.detector.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.plagiarism.detector.config.AppProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.time.Instant;

/**
 * Verifies a Google Sign-In ID token via Google's tokeninfo endpoint rather
 * than pulling in a full Google SDK -- the same "call a small HTTP endpoint
 * and validate the response" approach as SemanticSimilarityClient.
 */
@Service
public class GoogleAuthClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String TOKENINFO_URL = "https://oauth2.googleapis.com/tokeninfo";

    private final WebClient webClient = WebClient.builder().baseUrl(TOKENINFO_URL).build();
    private final AppProperties appProperties;

    public GoogleAuthClient(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public GoogleIdentity verify(String idToken) {
        TokenInfo info;
        try {
            info = webClient.get()
                    .uri(uriBuilder -> uriBuilder.queryParam("id_token", idToken).build())
                    .retrieve()
                    .bodyToMono(TokenInfo.class)
                    .timeout(TIMEOUT)
                    .block();
        } catch (Exception e) {
            throw new GoogleAuthException("Could not verify Google sign-in token");
        }

        if (info == null) {
            throw new GoogleAuthException("Could not verify Google sign-in token");
        }
        String expectedAudience = appProperties.getGoogle().getClientId();
        if (expectedAudience == null || expectedAudience.isBlank()) {
            throw new GoogleAuthException(
                    "Google sign-in is not configured on this server (app.google.client-id is unset)");
        }
        if (!expectedAudience.equals(info.aud)) {
            throw new GoogleAuthException("Google sign-in token was issued for a different client");
        }
        if (info.exp == null || Instant.ofEpochSecond(Long.parseLong(info.exp)).isBefore(Instant.now())) {
            throw new GoogleAuthException("Google sign-in token has expired");
        }
        return new GoogleIdentity(info.sub, info.email, info.name);
    }

    public record GoogleIdentity(String sub, String email, String name) {
    }

    private static class TokenInfo {
        public String aud;
        public String sub;
        public String email;
        public String name;
        public String exp;

        @JsonProperty("email_verified")
        public String emailVerified;
    }
}
