package com.plagiarism.detector.service;

public class GrammarCheckException extends RuntimeException {
    public GrammarCheckException(String message, Throwable cause) {
        super(message, cause);
    }
}
