package com.plagiarism.detector.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "documents")
public class DocumentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;

    // Plain TEXT column, not @Lob: PostgreSQL's @Lob mapping for String uses
    // OID-based Large Objects, which require an open transaction to stream --
    // that breaks when the entity is read back for JSON serialization after
    // the repository's transaction has already closed ("Large Objects may
    // not be used in auto-commit mode"). Postgres' native TEXT type has no
    // meaningful size limit, so @Lob buys nothing here and only causes harm.
    @Column(nullable = false, columnDefinition = "TEXT")
    private String extractedText;

    @Column(nullable = false)
    private Instant uploadedAt = Instant.now();

    /** Heuristic AI-writing-likelihood indicator in [0, 1]; see AiLikelihoodService. Null for documents uploaded before this field existed. */
    private Double aiLikelihoodScore;

    /** Owning user; null for documents uploaded before accounts existed. */
    private Long userId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(Instant uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public Double getAiLikelihoodScore() {
        return aiLikelihoodScore;
    }

    public void setAiLikelihoodScore(Double aiLikelihoodScore) {
        this.aiLikelihoodScore = aiLikelihoodScore;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
