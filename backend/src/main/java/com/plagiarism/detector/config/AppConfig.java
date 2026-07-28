package com.plagiarism.detector.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties({PlagiarismProperties.class, AppProperties.class})
public class AppConfig {

    @Bean
    public WebClient semanticServiceWebClient(PlagiarismProperties properties) {
        return WebClient.builder()
                .baseUrl(properties.getSemanticService().getBaseUrl())
                .build();
    }
}
