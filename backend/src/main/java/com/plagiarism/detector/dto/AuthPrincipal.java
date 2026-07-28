package com.plagiarism.detector.dto;

/** The Authentication principal for a logged-in session. */
public record AuthPrincipal(Long userId, String email) {
}
