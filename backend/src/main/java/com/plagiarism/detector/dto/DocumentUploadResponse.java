package com.plagiarism.detector.dto;

public record DocumentUploadResponse(
        Long documentId,
        String fileName,
        int extractedCharacterCount,
        Double aiLikelihoodScore
) {
}
