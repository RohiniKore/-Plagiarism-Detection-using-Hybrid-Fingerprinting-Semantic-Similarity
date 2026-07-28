package com.plagiarism.detector.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "plagiarism")
public class PlagiarismProperties {

    private final Winnowing winnowing = new Winnowing();
    private final Hybrid hybrid = new Hybrid();
    private final SemanticService semanticService = new SemanticService();

    public Winnowing getWinnowing() {
        return winnowing;
    }

    public Hybrid getHybrid() {
        return hybrid;
    }

    public SemanticService getSemanticService() {
        return semanticService;
    }

    public static class Winnowing {
        private int kgramSize = 5;
        private int windowSize = 4;

        public int getKgramSize() {
            return kgramSize;
        }

        public void setKgramSize(int kgramSize) {
            this.kgramSize = kgramSize;
        }

        public int getWindowSize() {
            return windowSize;
        }

        public void setWindowSize(int windowSize) {
            this.windowSize = windowSize;
        }
    }

    public static class Hybrid {
        private double defaultAlpha = 0.5;

        public double getDefaultAlpha() {
            return defaultAlpha;
        }

        public void setDefaultAlpha(double defaultAlpha) {
            this.defaultAlpha = defaultAlpha;
        }
    }

    public static class SemanticService {
        private String baseUrl = "http://localhost:8000";

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }
    }
}
