package com.plagiarism.detector.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "comparison_results")
public class ComparisonResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long sourceDocumentId;

    @Column(nullable = false)
    private Long targetDocumentId;

    @Column(nullable = false)
    private double syntacticScore;

    @Column(nullable = false)
    private double semanticScore;

    @Column(nullable = false)
    private double hybridScore;

    @Column(nullable = false)
    private double alphaUsed;

    @Column(nullable = false)
    private Instant comparedAt = Instant.now();

    /** Owning user (the one who ran the comparison); null for comparisons run before accounts existed. */
    private Long userId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSourceDocumentId() {
        return sourceDocumentId;
    }

    public void setSourceDocumentId(Long sourceDocumentId) {
        this.sourceDocumentId = sourceDocumentId;
    }

    public Long getTargetDocumentId() {
        return targetDocumentId;
    }

    public void setTargetDocumentId(Long targetDocumentId) {
        this.targetDocumentId = targetDocumentId;
    }

    public double getSyntacticScore() {
        return syntacticScore;
    }

    public void setSyntacticScore(double syntacticScore) {
        this.syntacticScore = syntacticScore;
    }

    public double getSemanticScore() {
        return semanticScore;
    }

    public void setSemanticScore(double semanticScore) {
        this.semanticScore = semanticScore;
    }

    public double getHybridScore() {
        return hybridScore;
    }

    public void setHybridScore(double hybridScore) {
        this.hybridScore = hybridScore;
    }

    public double getAlphaUsed() {
        return alphaUsed;
    }

    public void setAlphaUsed(double alphaUsed) {
        this.alphaUsed = alphaUsed;
    }

    public Instant getComparedAt() {
        return comparedAt;
    }

    public void setComparedAt(Instant comparedAt) {
        this.comparedAt = comparedAt;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
