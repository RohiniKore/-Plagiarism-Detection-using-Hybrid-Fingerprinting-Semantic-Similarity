package com.plagiarism.detector.service;

import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class TextExtractionService {

    private final Tika tika = new Tika();

    public String extract(MultipartFile file) {
        try {
            return tika.parseToString(file.getInputStream());
        } catch (IOException | org.apache.tika.exception.TikaException e) {
            throw new IllegalArgumentException("Could not extract text from file: " + file.getOriginalFilename(), e);
        }
    }
}
