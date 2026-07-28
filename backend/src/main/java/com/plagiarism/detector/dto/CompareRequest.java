package com.plagiarism.detector.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record CompareRequest(
        @NotNull Long sourceDocumentId,
        @NotNull Long targetDocumentId,
        @DecimalMin("0.0") @DecimalMax("1.0") Double alpha
) {
}
