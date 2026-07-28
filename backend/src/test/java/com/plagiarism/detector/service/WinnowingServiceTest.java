package com.plagiarism.detector.service;

import com.plagiarism.detector.config.PlagiarismProperties;
import com.plagiarism.detector.dto.SyntacticResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WinnowingServiceTest {

    private WinnowingService winnowingService;
    private PreprocessingService preprocessingService;

    @BeforeEach
    void setUp() {
        PlagiarismProperties properties = new PlagiarismProperties();
        properties.getWinnowing().setKgramSize(5);
        properties.getWinnowing().setWindowSize(4);
        winnowingService = new WinnowingService(properties);
        preprocessingService = new PreprocessingService();
    }

    @Test
    void identicalDocumentsScorePerfectSimilarity() {
        List<String> tokens = preprocessingService.tokenize(
                "The quick brown fox jumps over the lazy dog near the river bank every single morning");

        SyntacticResult result = winnowingService.compare(tokens, tokens);

        assertThat(result.jaccardScore()).isEqualTo(1.0);
        assertThat(result.matchedFingerprints()).isEqualTo(result.fingerprintCountA());
    }

    @Test
    void completelyDifferentDocumentsScoreLowSimilarity() {
        List<String> tokensA = preprocessingService.tokenize(
                "Quantum computing leverages superposition and entanglement to perform parallel computation");
        List<String> tokensB = preprocessingService.tokenize(
                "The chef prepared a delicious meal using fresh vegetables and aromatic spices tonight");

        SyntacticResult result = winnowingService.compare(tokensA, tokensB);

        assertThat(result.jaccardScore()).isLessThan(0.2);
    }

    @Test
    void copyPastedParagraphWithMinorEditsStillMatchesHighly() {
        List<String> tokensA = preprocessingService.tokenize(
                "Artificial intelligence is transforming the software industry at an unprecedented pace globally. "
                        + "Companies across every sector are investing heavily in machine learning research and "
                        + "development to remain competitive in this rapidly evolving technological landscape. "
                        + "Researchers continue to publish groundbreaking papers describing novel neural network "
                        + "architectures that push the boundaries of what automated systems can accomplish today.");
        List<String> tokensB = preprocessingService.tokenize(
                "Artificial intelligence is transforming the software industry at a remarkable pace globally. "
                        + "Companies across every sector are investing heavily in machine learning research and "
                        + "development to remain competitive in this fast changing technological landscape. "
                        + "Researchers continue to publish groundbreaking papers describing novel neural network "
                        + "architectures that push the boundaries of what intelligent systems can accomplish today.");

        SyntacticResult result = winnowingService.compare(tokensA, tokensB);

        assertThat(result.jaccardScore()).isGreaterThan(0.4);
    }

    @Test
    void paraphrasedTextWithNoSharedWordsScoresNearZero() {
        List<String> tokensA = preprocessingService.tokenize(
                "The government announced new economic policies to boost employment across the country");
        List<String> tokensB = preprocessingService.tokenize(
                "Authorities revealed fresh fiscal measures aimed at increasing job opportunities nationwide");

        SyntacticResult result = winnowingService.compare(tokensA, tokensB);

        assertThat(result.jaccardScore()).isLessThan(0.15);
    }

    @Test
    void shortDocumentsBelowKGramSizeYieldZeroScore() {
        List<String> tokensA = preprocessingService.tokenize("hello world");
        List<String> tokensB = preprocessingService.tokenize("hello world again");

        SyntacticResult result = winnowingService.compare(tokensA, tokensB);

        assertThat(result.jaccardScore()).isEqualTo(0.0);
    }
}
