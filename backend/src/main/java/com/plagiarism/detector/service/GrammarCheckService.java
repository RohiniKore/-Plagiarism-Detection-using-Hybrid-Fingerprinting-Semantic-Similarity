package com.plagiarism.detector.service;

import com.plagiarism.detector.dto.GrammarIssue;
import org.languagetool.JLanguageTool;
import org.languagetool.language.AmericanEnglish;
import org.languagetool.rules.RuleMatch;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

/**
 * Grammar/style checking via LanguageTool -- a mature open-source rule-based
 * checker, rather than reimplementing grammar rules from scratch. The
 * JLanguageTool instance loads its full English rule set at construction, so
 * it's built once and reused (mirrors the semantic service's @lru_cache model
 * load: expensive setup, cheap reuse).
 */
@Service
public class GrammarCheckService {

    private static final int CONTEXT_WINDOW = 30;
    private static final int MAX_SUGGESTIONS = 3;

    private final JLanguageTool languageTool = new JLanguageTool(new AmericanEnglish());

    public List<GrammarIssue> check(String text) {
        List<RuleMatch> matches;
        try {
            matches = languageTool.check(text);
        } catch (IOException e) {
            throw new GrammarCheckException("Grammar check failed", e);
        }
        return matches.stream().map(match -> toIssue(text, match)).toList();
    }

    private GrammarIssue toIssue(String text, RuleMatch match) {
        int contextStart = Math.max(0, match.getFromPos() - CONTEXT_WINDOW);
        int contextEnd = Math.min(text.length(), match.getToPos() + CONTEXT_WINDOW);
        String context = text.substring(contextStart, contextEnd).trim();

        List<String> suggestions = match.getSuggestedReplacements().stream()
                .limit(MAX_SUGGESTIONS)
                .toList();

        return new GrammarIssue(
                match.getMessage(),
                match.getShortMessage(),
                match.getFromPos(),
                match.getToPos() - match.getFromPos(),
                match.getRule().getId(),
                match.getRule().getCategory().getName(),
                suggestions,
                context
        );
    }
}
