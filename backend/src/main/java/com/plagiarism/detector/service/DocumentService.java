package com.plagiarism.detector.service;

import com.plagiarism.detector.entity.DocumentEntity;
import com.plagiarism.detector.repository.DocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {

    private final TextExtractionService textExtractionService;
    private final DocumentRepository documentRepository;
    private final AiLikelihoodService aiLikelihoodService;

    public DocumentService(
            TextExtractionService textExtractionService,
            DocumentRepository documentRepository,
            AiLikelihoodService aiLikelihoodService
    ) {
        this.textExtractionService = textExtractionService;
        this.documentRepository = documentRepository;
        this.aiLikelihoodService = aiLikelihoodService;
    }

    public DocumentEntity upload(MultipartFile file, Long userId) {
        String text = textExtractionService.extract(file);
        DocumentEntity entity = new DocumentEntity();
        entity.setFileName(file.getOriginalFilename());
        entity.setExtractedText(text);
        entity.setAiLikelihoodScore(aiLikelihoodService.score(text));
        entity.setUserId(userId);
        return documentRepository.save(entity);
    }

    public DocumentEntity getOrThrow(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException(id));
    }
}
