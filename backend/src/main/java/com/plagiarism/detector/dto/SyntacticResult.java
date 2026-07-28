package com.plagiarism.detector.dto;

/**
 * Result of the Winnowing-based syntactic comparison between two documents.
 */
public record SyntacticResult(
        double jaccardScore,
        int matchedFingerprints,
        int fingerprintCountA,
        int fingerprintCountB
) {
}
