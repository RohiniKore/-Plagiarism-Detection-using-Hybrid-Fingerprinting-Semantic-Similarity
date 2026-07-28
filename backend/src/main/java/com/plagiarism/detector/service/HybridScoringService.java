package com.plagiarism.detector.service;

import com.plagiarism.detector.config.PlagiarismProperties;
import com.plagiarism.detector.dto.CompareResponse;
import com.plagiarism.detector.dto.SemanticResult;
import com.plagiarism.detector.dto.SyntacticResult;
import com.plagiarism.detector.entity.ComparisonResult;
import com.plagiarism.detector.entity.DocumentEntity;
import com.plagiarism.detector.repository.ComparisonResultRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Fuses the syntactic (Winnowing) and semantic (embedding) scores:
 *
 *   hybrid = alpha * syntactic + (1 - alpha) * semantic
 *
 * alpha is the tunable weight from the paper's experiment design -- sweeping
 * it (e.g. 0, 0.3, 0.5, 0.7, 1.0) and comparing F1 against a labeled corpus
 * is what motivates picking a blended value over either method alone.
 */
@Service
public class HybridScoringService {

    private final WinnowingService winnowingService;
    private final SemanticSimilarityClient semanticSimilarityClient;
    private final PreprocessingService preprocessingService;
    private final ComparisonResultRepository comparisonResultRepository;
    private final PlagiarismProperties properties;

    public HybridScoringService(
            WinnowingService winnowingService,
            SemanticSimilarityClient semanticSimilarityClient,
            PreprocessingService preprocessingService,
            ComparisonResultRepository comparisonResultRepository,
            PlagiarismProperties properties
    ) {
        this.winnowingService = winnowingService;
        this.semanticSimilarityClient = semanticSimilarityClient;
        this.preprocessingService = preprocessingService;
        this.comparisonResultRepository = comparisonResultRepository;
        this.properties = properties;
    }

    public CompareResponse compare(DocumentEntity source, DocumentEntity target, Double requestedAlpha, Long userId) {
        double alpha = requestedAlpha != null ? requestedAlpha : properties.getHybrid().getDefaultAlpha();

        List<String> tokensA = preprocessingService.tokenize(source.getExtractedText());
        List<String> tokensB = preprocessingService.tokenize(target.getExtractedText());
        SyntacticResult syntactic = winnowingService.compare(tokensA, tokensB);

        List<String> sentencesA = preprocessingService.splitSentences(source.getExtractedText());
        List<String> sentencesB = preprocessingService.splitSentences(target.getExtractedText());
        SemanticResult semantic = semanticSimilarityClient.compare(sentencesA, sentencesB);
        semantic = withCitationFlags(semantic, source.getExtractedText());

        double hybridScore = alpha * syntactic.jaccardScore() + (1 - alpha) * semantic.semanticScore();

        ComparisonResult entity = new ComparisonResult();
        entity.setSourceDocumentId(source.getId());
        entity.setTargetDocumentId(target.getId());
        entity.setSyntacticScore(syntactic.jaccardScore());
        entity.setSemanticScore(semantic.semanticScore());
        entity.setHybridScore(hybridScore);
        entity.setAlphaUsed(alpha);
        entity.setUserId(userId);
        ComparisonResult saved = comparisonResultRepository.save(entity);

        return new CompareResponse(
                saved.getId(),
                source.getId(),
                target.getId(),
                syntactic.jaccardScore(),
                semantic.semanticScore(),
                hybridScore,
                alpha,
                syntactic,
                semantic,
                sentencesA,
                source.getAiLikelihoodScore(),
                target.getAiLikelihoodScore()
        );
    }

    /** Fills in each match's cited flag by checking the source document's raw text. */
    private SemanticResult withCitationFlags(SemanticResult semantic, String sourceRawText) {
        List<SemanticResult.SentenceMatch> withCited = semantic.topMatches().stream()
                .map(match -> match.withCited(preprocessingService.isCited(sourceRawText, match.sentenceA())))
                .toList();
        return new SemanticResult(semantic.semanticScore(), semantic.aToBScore(), semantic.bToAScore(), withCited);
    }
}
