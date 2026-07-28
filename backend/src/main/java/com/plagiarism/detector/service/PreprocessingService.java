package com.plagiarism.detector.service;

import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Normalizes raw extracted text into the token/sentence streams the
 * syntactic (Winnowing) and semantic pipelines operate on.
 */
@Service
public class PreprocessingService {

    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9\\s]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    // Trailing closing-quote is optional so a quoted clause ending a sentence
    // (`...vision." Many researchers...`) still splits into two sentences.
    private static final Pattern SENTENCE_BOUNDARY = Pattern.compile("(?<=[.!?][\"“”]?)\\s+");

    private static final int CITATION_WINDOW = 40;
    private static final Pattern QUOTE_CHAR = Pattern.compile("[\"“”]");
    // Author name inside the parens is optional so both "(Smith, 2020)" and
    // "Smith (2020)" (year-only parenthetical) count as a citation marker.
    private static final Pattern CITATION_MARKER = Pattern.compile(
            "\\(\\s*(?:[A-Z][\\w.]+(?:,?\\s(?:et al\\.?|and|&)\\s?[\\w.]*)?,?\\s?)?\\d{4}[a-z]?\\s*\\)|\\[\\d+\\]"
    );

    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "and", "or", "but", "if", "then", "so", "of", "in", "on", "at",
            "to", "for", "with", "by", "is", "are", "was", "were", "be", "been", "being",
            "this", "that", "these", "those", "it", "its", "as", "from", "into", "than",
            "such", "not", "no", "nor", "do", "does", "did", "has", "have", "had", "will",
            "would", "can", "could", "shall", "should", "may", "might", "must", "about"
    );

    /**
     * Lowercases, strips punctuation, tokenizes on whitespace, and removes
     * stopwords -- the input the Winnowing k-gram generator consumes.
     */
    public List<String> tokenize(String rawText) {
        String normalized = normalize(rawText);
        return Arrays.stream(WHITESPACE.split(normalized))
                .filter(token -> !token.isBlank())
                .filter(token -> !STOPWORDS.contains(token))
                .collect(Collectors.toList());
    }

    /**
     * Splits raw text into sentences for the semantic (embedding-based)
     * pipeline, which needs sentence-level, not token-level, granularity.
     */
    public List<String> splitSentences(String rawText) {
        String cleaned = WHITESPACE.matcher(rawText.trim()).replaceAll(" ");
        return Arrays.stream(SENTENCE_BOUNDARY.split(cleaned))
                .map(String::trim)
                .filter(s -> s.length() > 3)
                .collect(Collectors.toList());
    }

    /**
     * Best-effort check for whether a sentence, as it appears in the raw source
     * text, is a direct quotation or immediately followed by a citation marker
     * (author-year or numbered reference) -- used to distinguish properly
     * attributed overlap from uncredited copying. Returns false if the sentence
     * can't be located verbatim (e.g. it was normalized before matching).
     */
    public boolean isCited(String rawText, String sentence) {
        if (rawText == null || sentence == null || sentence.isBlank()) {
            return false;
        }
        String trimmed = sentence.trim();
        int start = rawText.indexOf(trimmed);
        if (start < 0) {
            return false;
        }
        int end = start + trimmed.length();

        // Citation marker anywhere in the sentence itself ("Smith (2020) found
        // that...", "...found that (Smith, 2020).") or immediately after it,
        // with only whitespace in between (the marker trails a standalone
        // quoted sentence) -- NOT a wider window, which would also match a
        // citation that actually belongs to the *next* sentence.
        if (CITATION_MARKER.matcher(trimmed).find()) {
            return true;
        }
        int afterEnd = Math.min(rawText.length(), end + CITATION_WINDOW);
        String immediatelyAfter = rawText.substring(end, afterEnd).stripLeading();
        if (CITATION_MARKER.matcher(immediatelyAfter).lookingAt()) {
            return true;
        }

        // Self-contained quotation ("According to X, \"quoted text.\"") or a
        // quotation whose open/close quotes straddle the sentence boundary.
        long quotesInSentence = QUOTE_CHAR.matcher(trimmed).results().count();
        if (quotesInSentence >= 2) {
            return true;
        }
        int beforeStart = Math.max(0, start - CITATION_WINDOW);
        String before = rawText.substring(beforeStart, start);
        String after = rawText.substring(end, afterEnd);
        return QUOTE_CHAR.matcher(before).find() && QUOTE_CHAR.matcher(after).find();
    }

    private String normalize(String rawText) {
        String lower = rawText.toLowerCase();
        String noPunctuation = NON_ALPHANUMERIC.matcher(lower).replaceAll(" ");
        return WHITESPACE.matcher(noPunctuation).replaceAll(" ").trim();
    }
}
