package com.plagiarism.detector.service;

import com.plagiarism.detector.config.PlagiarismProperties;
import com.plagiarism.detector.dto.SyntacticResult;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Syntactic similarity via the Winnowing algorithm (Schleimer, Wilkerson &
 * Aiken, 2003): documents are reduced to a small, robust set of hash
 * "fingerprints" that survive local edits, then compared with Jaccard
 * similarity. This catches copy-paste and lightly-edited plagiarism but,
 * being purely lexical, misses paraphrasing -- hence pairing it with the
 * semantic (embedding) pipeline in HybridScoringService.
 */
@Service
public class WinnowingService {

    private final PlagiarismProperties properties;

    public WinnowingService(PlagiarismProperties properties) {
        this.properties = properties;
    }

    /** Generates the fingerprint set for one document's tokens. */
    public Set<Long> fingerprint(List<String> tokens) {
        int k = properties.getWinnowing().getKgramSize();
        int w = properties.getWinnowing().getWindowSize();

        if (tokens.size() < k) {
            return Set.of();
        }

        List<Long> hashes = hashKGrams(tokens, k);
        return selectFingerprints(hashes, w);
    }

    /** Jaccard similarity between two fingerprint sets, in [0, 1]. */
    public SyntacticResult compare(List<String> tokensA, List<String> tokensB) {
        Set<Long> fingerprintsA = fingerprint(tokensA);
        Set<Long> fingerprintsB = fingerprint(tokensB);

        if (fingerprintsA.isEmpty() || fingerprintsB.isEmpty()) {
            return new SyntacticResult(0.0, 0, fingerprintsA.size(), fingerprintsB.size());
        }

        Set<Long> intersection = new HashSet<>(fingerprintsA);
        intersection.retainAll(fingerprintsB);

        Set<Long> union = new HashSet<>(fingerprintsA);
        union.addAll(fingerprintsB);

        double jaccard = (double) intersection.size() / union.size();
        return new SyntacticResult(jaccard, intersection.size(), fingerprintsA.size(), fingerprintsB.size());
    }

    /** Rolling polynomial hash of every contiguous k-gram of tokens. */
    private List<Long> hashKGrams(List<String> tokens, int k) {
        List<Long> hashes = new java.util.ArrayList<>(tokens.size() - k + 1);
        for (int i = 0; i <= tokens.size() - k; i++) {
            long hash = 0;
            for (int j = i; j < i + k; j++) {
                hash = hash * 31 + tokens.get(j).hashCode();
            }
            hashes.add(hash);
        }
        return hashes;
    }

    /**
     * Classic Winnowing selection: slide a window of w consecutive hashes,
     * keep the rightmost minimum in each window. Guarantees every window of
     * w hashes contributes at least one fingerprint (bounded worst-case
     * detection), while suppressing near-duplicate neighboring hashes.
     */
    private Set<Long> selectFingerprints(List<Long> hashes, int w) {
        Set<Long> fingerprints = new HashSet<>();
        if (hashes.size() < w) {
            fingerprints.addAll(hashes);
            return fingerprints;
        }

        Deque<Integer> minCandidates = new ArrayDeque<>(); // indices, values increasing
        int previousMinIndex = -1;

        for (int i = 0; i < hashes.size(); i++) {
            while (!minCandidates.isEmpty() && hashes.get(minCandidates.peekLast()) >= hashes.get(i)) {
                minCandidates.pollLast();
            }
            minCandidates.addLast(i);

            while (minCandidates.peekFirst() <= i - w) {
                minCandidates.pollFirst();
            }

            if (i >= w - 1) {
                int currentMinIndex = minCandidates.peekFirst();
                if (currentMinIndex != previousMinIndex) {
                    fingerprints.add(hashes.get(currentMinIndex));
                    previousMinIndex = currentMinIndex;
                }
            }
        }
        return fingerprints;
    }
}
