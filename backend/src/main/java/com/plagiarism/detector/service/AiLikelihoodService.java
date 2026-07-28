package com.plagiarism.detector.service;

import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * AI-writing-likelihood indicator in [0, 1]. Primary signal is a real trained
 * classifier (RoBERTa fine-tuned on the HC3 human-vs-ChatGPT dataset, served
 * by the semantic service's /ai-detect endpoint -- see AiDetectionClient).
 * If that service is unreachable (not running, model still downloading,
 * timeout), falls back to a cheap local heuristic combining two weak
 * stylometric signals so document upload never hard-fails on this feature:
 *
 *   1. Low "burstiness" -- LLM sentences tend toward uniform length, while
 *      human writing varies more (Schleimer-esque idea applied to sentence
 *      length rather than n-grams).
 *   2. A high rate of stock transition/filler phrases LLMs overuse
 *      ("furthermore", "it is important to note", "delve into", ...).
 *
 * Either way: this is NOT a certified AI-detector and cannot attribute text
 * to a specific model (ChatGPT, Gemini, Claude, etc) -- treat the result as
 * a signal worth a human's attention, not a verdict.
 */
@Service
public class AiLikelihoodService {

    private static final List<String> LLM_STOCK_PHRASES = List.of(
            "furthermore", "moreover", "additionally", "in conclusion", "overall,",
            "in summary", "it is important to note", "it's important to note",
            "in today's world", "in the realm of", "delve into", "delves into",
            "underscores", "plays a crucial role", "plays a vital role",
            "on the other hand", "as a result", "in essence", "ultimately",
            "one must consider", "it is worth noting", "in the context of"
    );

    private final PreprocessingService preprocessingService;
    private final AiDetectionClient aiDetectionClient;

    public AiLikelihoodService(PreprocessingService preprocessingService, AiDetectionClient aiDetectionClient) {
        this.preprocessingService = preprocessingService;
        this.aiDetectionClient = aiDetectionClient;
    }

    /** Returns an AI-likelihood score in [0, 1]; higher leans more AI-like. */
    public double score(String rawText) {
        return aiDetectionClient.detect(rawText).orElseGet(() -> heuristicScore(rawText));
    }

    private double heuristicScore(String rawText) {
        List<String> sentences = preprocessingService.splitSentences(rawText);
        if (sentences.size() < 3) {
            return 0.0;
        }
        return clamp(0.5 * burstinessSignal(sentences) + 0.5 * stockPhraseSignal(rawText));
    }

    private double burstinessSignal(List<String> sentences) {
        double[] lengths = sentences.stream().mapToDouble(s -> s.trim().split("\\s+").length).toArray();
        double mean = Arrays.stream(lengths).average().orElse(0.0);
        if (mean == 0.0) {
            return 0.0;
        }
        double variance = Arrays.stream(lengths).map(len -> (len - mean) * (len - mean)).average().orElse(0.0);
        double coefficientOfVariation = Math.sqrt(variance) / mean;
        // Human prose typically has CoV around 0.4-0.6+; unusually uniform
        // sentence lengths (low CoV) lean AI-like.
        return clamp(1.0 - coefficientOfVariation / 0.5);
    }

    private double stockPhraseSignal(String rawText) {
        String lower = rawText.toLowerCase();
        long distinctPhraseHits = LLM_STOCK_PHRASES.stream().filter(lower::contains).count();
        int wordCount = Math.max(1, rawText.trim().split("\\s+").length);
        double phrasesPer100Words = (distinctPhraseHits * 100.0) / wordCount;
        // Two or more distinct hallmark phrases per 100 words is a fairly
        // strong tell; scale so that hits to 1.0.
        return clamp(phrasesPer100Words / 2.0);
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
