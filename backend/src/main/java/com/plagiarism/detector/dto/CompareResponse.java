package com.plagiarism.detector.dto;

import java.util.List;

public record CompareResponse(
        Long comparisonId,
        Long sourceDocumentId,
        Long targetDocumentId,
        double syntacticScore,
        double semanticScore,
        double hybridScore,
        double alphaUsed,
        SyntacticResult syntacticDetail,
        SemanticResult semanticDetail,
        List<String> sourceSentences,
        Double sourceAiLikelihood,
        Double targetAiLikelihood
) {
}
