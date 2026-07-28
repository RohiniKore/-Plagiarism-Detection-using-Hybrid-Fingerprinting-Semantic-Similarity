package com.plagiarism.detector.dto;

import java.util.List;

/**
 * Result of the embedding-based semantic comparison, as returned by the
 * Python semantic-similarity microservice.
 */
public record SemanticResult(
        double semanticScore,
        double aToBScore,
        double bToAScore,
        List<SentenceMatch> topMatches
) {
    /** matchType is "VERBATIM" or "PARAPHRASE"; cited is filled in by HybridScoringService. */
    public record SentenceMatch(
            String sentenceA,
            String bestMatchB,
            double similarity,
            double lexicalOverlap,
            String matchType,
            int sentenceAIndex,
            int sentenceBIndex,
            boolean cited
    ) {
        public SentenceMatch withCited(boolean cited) {
            return new SentenceMatch(sentenceA, bestMatchB, similarity, lexicalOverlap, matchType,
                    sentenceAIndex, sentenceBIndex, cited);
        }
    }

    public static SemanticResult unavailable() {
        return new SemanticResult(0.0, 0.0, 0.0, List.of());
    }
}
