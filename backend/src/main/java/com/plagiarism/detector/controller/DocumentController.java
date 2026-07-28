package com.plagiarism.detector.controller;

import com.plagiarism.detector.dto.AuthPrincipal;
import com.plagiarism.detector.dto.DocumentUploadResponse;
import com.plagiarism.detector.dto.GrammarIssue;
import com.plagiarism.detector.entity.DocumentEntity;
import com.plagiarism.detector.repository.DocumentRepository;
import com.plagiarism.detector.service.DocumentService;
import com.plagiarism.detector.service.GrammarCheckService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;
    private final DocumentRepository documentRepository;
    private final GrammarCheckService grammarCheckService;

    public DocumentController(
            DocumentService documentService,
            DocumentRepository documentRepository,
            GrammarCheckService grammarCheckService
    ) {
        this.documentService = documentService;
        this.documentRepository = documentRepository;
        this.grammarCheckService = grammarCheckService;
    }

    @PostMapping("/upload")
    public DocumentUploadResponse upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        DocumentEntity saved = documentService.upload(file, principal.userId());
        return new DocumentUploadResponse(
                saved.getId(), saved.getFileName(), saved.getExtractedText().length(), saved.getAiLikelihoodScore());
    }

    @GetMapping
    public List<DocumentEntity> list(@AuthenticationPrincipal AuthPrincipal principal) {
        return documentRepository.findByUserId(principal.userId());
    }

    @GetMapping("/{id}")
    public DocumentEntity get(@PathVariable Long id) {
        return documentService.getOrThrow(id);
    }

    @GetMapping("/{id}/grammar")
    public List<GrammarIssue> grammar(@PathVariable Long id) {
        DocumentEntity document = documentService.getOrThrow(id);
        return grammarCheckService.check(document.getExtractedText());
    }
}
