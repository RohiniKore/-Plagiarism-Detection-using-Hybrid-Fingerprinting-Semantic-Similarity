package com.plagiarism.detector.repository;

import com.plagiarism.detector.entity.ComparisonResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComparisonResultRepository extends JpaRepository<ComparisonResult, Long> {
    List<ComparisonResult> findByUserIdOrderByComparedAtDesc(Long userId);
}
