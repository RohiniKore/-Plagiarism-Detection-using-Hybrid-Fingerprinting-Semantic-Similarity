package com.plagiarism.detector.dto;

import java.util.List;

public record GrammarIssue(
        String message,
        String shortMessage,
        int offset,
        int length,
        String ruleId,
        String category,
        List<String> suggestions,
        String context
) {
}
