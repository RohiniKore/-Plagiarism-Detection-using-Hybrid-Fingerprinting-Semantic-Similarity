package com.plagiarism.detector.dto;

/**
 * Dev-mode password reset: resetLink is returned directly instead of emailed
 * (no email provider configured for this project). Swap for real email
 * delivery by sending resetLink instead of returning it, in AuthService.
 */
public record ForgotPasswordResponse(String message, String resetLink) {
}
