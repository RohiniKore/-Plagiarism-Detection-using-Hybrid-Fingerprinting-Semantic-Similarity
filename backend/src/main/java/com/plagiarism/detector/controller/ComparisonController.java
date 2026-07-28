package com.plagiarism.detector.controller;

import com.plagiarism.detector.dto.AuthPrincipal;
import com.plagiarism.detector.dto.CompareRequest;
import com.plagiarism.detector.dto.CompareResponse;
import com.plagiarism.detector.entity.ComparisonResult;
import com.plagiarism.detector.entity.DocumentEntity;
import com.plagiarism.detector.repository.ComparisonResultRepository;
import com.plagiarism.detector.service.DocumentService;
import com.plagiarism.detector.service.HybridScoringService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comparisons")
public class ComparisonController {

    private final HybridScoringService hybridScoringService;
    private final DocumentService documentService;
    private final ComparisonResultRepository comparisonResultRepository;

    public ComparisonController(
            HybridScoringService hybridScoringService,
            DocumentService documentService,
            ComparisonResultRepository comparisonResultRepository
    ) {
        this.hybridScoringService = hybridScoringService;
        this.documentService = documentService;
        this.comparisonResultRepository = comparisonResultRepository;
    }

    @PostMapping("/compare")
    public CompareResponse compare(
            @Valid @RequestBody CompareRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        DocumentEntity source = documentService.getOrThrow(request.sourceDocumentId());
        DocumentEntity target = documentService.getOrThrow(request.targetDocumentId());
        return hybridScoringService.compare(source, target, request.alpha(), principal.userId());
    }

    @GetMapping
    public List<ComparisonResult> history(@AuthenticationPrincipal AuthPrincipal principal) {
        return comparisonResultRepository.findByUserIdOrderByComparedAtDesc(principal.userId());
    }
}
