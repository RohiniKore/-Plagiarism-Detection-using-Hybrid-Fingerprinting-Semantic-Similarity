package com.plagiarism.detector.dto;

import com.plagiarism.detector.entity.UserAccount;

import java.time.Instant;

public record UserResponse(Long id, String email, String displayName, Instant createdAt) {
    public static UserResponse from(UserAccount user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getCreatedAt());
    }
}
