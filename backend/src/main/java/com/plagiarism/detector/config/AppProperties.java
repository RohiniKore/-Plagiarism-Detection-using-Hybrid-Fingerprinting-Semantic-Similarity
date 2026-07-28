package com.plagiarism.detector.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** General app config (auth/frontend), separate from PlagiarismProperties (detection tuning). */
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String frontendBaseUrl = "http://localhost:5173";
    private final Google google = new Google();

    public String getFrontendBaseUrl() {
        return frontendBaseUrl;
    }

    public void setFrontendBaseUrl(String frontendBaseUrl) {
        this.frontendBaseUrl = frontendBaseUrl;
    }

    public Google getGoogle() {
        return google;
    }

    public static class Google {
        /** Google OAuth Client ID; placeholder until a real one is configured in Google Cloud Console. */
        private String clientId = "";

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }
    }
}
