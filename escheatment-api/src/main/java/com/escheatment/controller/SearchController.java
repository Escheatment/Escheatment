package com.escheatment.controller;

import com.escheatment.model.SearchResult;
import com.escheatment.service.MatchingEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Search API — the primary consumer-facing endpoint.
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private static final Logger log = LoggerFactory.getLogger(SearchController.class);
    private final MatchingEngine matchingEngine;

    public SearchController(MatchingEngine matchingEngine) {
        this.matchingEngine = matchingEngine;
    }

    /**
     * Full search with fuzzy matching.
     *
     * GET /api/search?name=John+Smith&state=CA
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> search(
            @RequestParam String name,
            @RequestParam(required = false) String state) {

        log.info("Search request: name='{}', state='{}'", name, state);

        if (name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Name parameter is required",
                    "results", List.of()
            ));
        }

        List<SearchResult> results = matchingEngine.search(name, state);

        return ResponseEntity.ok(Map.of(
                "query", name,
                "state", state != null ? state : "ALL",
                "totalResults", results.size(),
                "results", results
        ));
    }

    /**
     * Exact match only (faster, higher confidence).
     *
     * GET /api/search/exact?name=John+Smith&state=CA
     */
    @GetMapping("/exact")
    public ResponseEntity<Map<String, Object>> searchExact(
            @RequestParam String name,
            @RequestParam(required = false) String state) {

        List<SearchResult> results = matchingEngine.searchExact(name, state);

        return ResponseEntity.ok(Map.of(
                "query", name,
                "state", state != null ? state : "ALL",
                "matchType", "EXACT",
                "totalResults", results.size(),
                "results", results
        ));
    }
}
