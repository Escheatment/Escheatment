package com.escheatment.service;

import com.escheatment.model.SearchResult;
import com.escheatment.model.UnclaimedProperty;
import com.escheatment.repository.UnclaimedPropertyRepository;
import org.apache.commons.codec.language.Metaphone;
import org.apache.commons.codec.language.Soundex;
import org.apache.commons.text.similarity.JaroWinklerSimilarity;
import org.apache.commons.text.similarity.LevenshteinDistance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Core matching engine — the "secret sauce" of the platform.
 *
 * Search pipeline:
 *   1. Exact match (highest confidence)
 *   2. Normalized/case-insensitive match
 *   3. Fuzzy match (Jaro-Winkler, threshold-based)
 *   4. Phonetic match (Soundex + Metaphone)
 *
 * Results are scored 0.0 - 1.0 and deduplicated.
 */
@Service
public class MatchingEngine {

    private static final Logger log = LoggerFactory.getLogger(MatchingEngine.class);

    private final UnclaimedPropertyRepository repository;
    private final JaroWinklerSimilarity jaroWinkler = new JaroWinklerSimilarity();
    private final LevenshteinDistance levenshtein = LevenshteinDistance.getDefaultInstance();
    private final Soundex soundex = new Soundex();
    private final Metaphone metaphone = new Metaphone();

    @Value("${app.matching.fuzzy-threshold:0.85}")
    private double fuzzyThreshold;

    @Value("${app.matching.max-results:100}")
    private int maxResults;

    public MatchingEngine(UnclaimedPropertyRepository repository) {
        this.repository = repository;
    }

    /**
     * Main search method — runs through all matching stages.
     */
    public List<SearchResult> search(String name, String stateFilter) {
        if (name == null || name.isBlank()) {
            return Collections.emptyList();
        }

        String[] parts = parseName(name.trim());
        String firstName = parts[0];
        String lastName = parts[1];

        log.debug("Searching: firstName='{}', lastName='{}', state='{}'", firstName, lastName, stateFilter);

        // If only one name part provided, treat as last name
        if (lastName.isEmpty() && !firstName.isEmpty()) {
            lastName = firstName;
            firstName = "";
        }

        Map<Long, SearchResult> resultMap = new LinkedHashMap<>();

        // Stage 1: Exact match
        addExactMatches(resultMap, firstName, lastName, stateFilter);

        // Stage 2: LIKE-based pre-filter + fuzzy scoring
        addFuzzyMatches(resultMap, firstName, lastName, stateFilter);

        // Stage 3: Phonetic matching
        addPhoneticMatches(resultMap, firstName, lastName, stateFilter);

        // Sort by confidence score descending
        return resultMap.values().stream()
                .sorted(Comparator.comparingDouble(SearchResult::getConfidenceScore).reversed())
                .limit(maxResults)
                .collect(Collectors.toList());
    }

    /**
     * Quick exact-match search (fastest path).
     */
    public List<SearchResult> searchExact(String name, String stateFilter) {
        String[] parts = parseName(name.trim());
        String firstName = parts[0];
        String lastName = parts[1];

        if (lastName.isEmpty() && !firstName.isEmpty()) {
            lastName = firstName;
            firstName = "";
        }

        Map<Long, SearchResult> resultMap = new LinkedHashMap<>();
        addExactMatches(resultMap, firstName, lastName, stateFilter);

        return new ArrayList<>(resultMap.values());
    }

    // ---- Stage 1: Exact matching ----

    private void addExactMatches(Map<Long, SearchResult> resultMap,
                                 String firstName, String lastName, String stateFilter) {
        List<UnclaimedProperty> matches;

        if (!firstName.isEmpty() && stateFilter != null && !stateFilter.isBlank()) {
            matches = repository.findByLastNameIgnoreCaseAndFirstNameIgnoreCaseAndSourceState(
                    lastName, firstName, stateFilter.toUpperCase());
        } else if (!firstName.isEmpty()) {
            matches = repository.findByLastNameIgnoreCaseAndFirstNameIgnoreCase(lastName, firstName);
        } else if (stateFilter != null && !stateFilter.isBlank()) {
            matches = repository.findByLastNameIgnoreCaseAndSourceState(
                    lastName, stateFilter.toUpperCase());
        } else {
            matches = repository.findByLastNameIgnoreCase(lastName);
        }

        for (UnclaimedProperty p : matches) {
            double score = scoreExact(firstName, lastName, p);
            addResult(resultMap, p, score);
        }
    }

    private double scoreExact(String queryFirst, String queryLast, UnclaimedProperty record) {
        double score = 0.0;

        // Last name exact match = 0.6 base
        if (record.getLastName() != null &&
                record.getLastName().equalsIgnoreCase(queryLast)) {
            score = 0.6;
        }

        // First name exact match = +0.35
        if (!queryFirst.isEmpty() && record.getFirstName() != null &&
                record.getFirstName().equalsIgnoreCase(queryFirst)) {
            score += 0.35;
        } else if (queryFirst.isEmpty()) {
            // No first name in query — partial boost
            score += 0.15;
        }

        // Bonus for having amount data
        if (record.getReportedAmount() != null) {
            score += 0.05;
        }

        return Math.min(score, 1.0);
    }

    // ---- Stage 2: Fuzzy matching ----

    private void addFuzzyMatches(Map<Long, SearchResult> resultMap,
                                 String firstName, String lastName, String stateFilter) {
        // Get candidates via LIKE query (SQL-level pre-filter for performance)
        List<UnclaimedProperty> candidates;
        if (stateFilter != null && !stateFilter.isBlank()) {
            candidates = repository.findByLastNameContainingAndState(lastName, stateFilter.toUpperCase());
        } else {
            candidates = repository.findByLastNameContaining(lastName);
        }

        // Limit candidates to avoid scoring millions of records
        if (candidates.size() > 5000) {
            candidates = candidates.subList(0, 5000);
        }

        for (UnclaimedProperty p : candidates) {
            if (resultMap.containsKey(p.getId())) continue; // skip already matched

            double score = scoreFuzzy(firstName, lastName, p);
            if (score >= fuzzyThreshold) {
                addResult(resultMap, p, score);
            }
        }
    }

    private double scoreFuzzy(String queryFirst, String queryLast, UnclaimedProperty record) {
        double lastNameScore = 0.0;
        if (record.getLastName() != null) {
            lastNameScore = jaroWinkler.apply(
                    queryLast.toLowerCase(), record.getLastName().toLowerCase());
        }

        double firstNameScore = 0.0;
        if (!queryFirst.isEmpty() && record.getFirstName() != null) {
            firstNameScore = jaroWinkler.apply(
                    queryFirst.toLowerCase(), record.getFirstName().toLowerCase());
        } else if (queryFirst.isEmpty()) {
            firstNameScore = 0.5; // neutral when no first name in query
        }

        // Weighted: last name 60%, first name 35%, bonus 5%
        double score = (lastNameScore * 0.60) + (firstNameScore * 0.35);

        if (record.getReportedAmount() != null) {
            score += 0.05;
        }

        return Math.min(score, 1.0);
    }

    // ---- Stage 3: Phonetic matching ----

    private void addPhoneticMatches(Map<Long, SearchResult> resultMap,
                                    String firstName, String lastName, String stateFilter) {
        // Get a broad set of candidates and filter by phonetic similarity
        var candidates = repository.searchByName(
                lastName, PageRequest.of(0, 2000));

        String queryLastSoundex = safeSoundex(lastName);
        String queryLastMetaphone = metaphone.encode(lastName);

        for (UnclaimedProperty p : candidates) {
            if (resultMap.containsKey(p.getId())) continue;
            if (stateFilter != null && !stateFilter.isBlank()
                    && !stateFilter.equalsIgnoreCase(p.getSourceState())) continue;

            boolean soundexMatch = queryLastSoundex.equals(safeSoundex(p.getLastName()));
            boolean metaphoneMatch = queryLastMetaphone.equals(metaphone.encode(
                    p.getLastName() != null ? p.getLastName() : ""));

            if (soundexMatch || metaphoneMatch) {
                double baseScore = 0.70; // phonetic matches get lower confidence

                // Boost if first name also matches
                if (!firstName.isEmpty() && p.getFirstName() != null) {
                    double fnSim = jaroWinkler.apply(
                            firstName.toLowerCase(), p.getFirstName().toLowerCase());
                    baseScore += (fnSim * 0.20);
                }

                addResult(resultMap, p, Math.min(baseScore, 0.90));
            }
        }
    }

    // ---- Helpers ----

    private void addResult(Map<Long, SearchResult> resultMap, UnclaimedProperty p, double score) {
        if (resultMap.containsKey(p.getId())) {
            // Keep the higher score
            if (resultMap.get(p.getId()).getConfidenceScore() >= score) return;
        }
        resultMap.put(p.getId(), SearchResult.from(p, Math.round(score * 100.0) / 100.0));
    }

    /**
     * Simple name parser — splits "first last" or "last, first" format.
     */
    private String[] parseName(String input) {
        if (input.contains(",")) {
            String[] parts = input.split(",", 2);
            String last = parts[0].trim();
            String first = parts.length > 1 ? parts[1].trim().split("\\s+")[0] : "";
            return new String[]{first, last};
        }

        String[] parts = input.trim().split("\\s+");
        if (parts.length == 1) {
            return new String[]{"", parts[0]};
        }
        return new String[]{parts[0], parts[parts.length - 1]};
    }

    private String safeSoundex(String input) {
        try {
            return soundex.encode(input != null ? input : "");
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}
