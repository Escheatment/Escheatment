package com.escheatment.controller;

import com.escheatment.adapter.StateAdapter;
import com.escheatment.model.IngestionJob;
import com.escheatment.service.IngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Admin API — manages ingestion pipeline.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);
    private final IngestionService ingestionService;

    public AdminController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    /**
     * Trigger ingestion for a specific state.
     *
     * POST /api/admin/ingest/CA
     */
    @PostMapping("/ingest/{stateCode}")
    public ResponseEntity<Map<String, Object>> triggerIngestion(@PathVariable String stateCode) {
        log.info("Manual ingestion triggered for state: {}", stateCode);

        try {
            IngestionJob job = ingestionService.ingest(stateCode);
            return ResponseEntity.ok(Map.of(
                    "message", "Ingestion completed for " + stateCode.toUpperCase(),
                    "job", jobToMap(job)
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", "Ingestion failed: " + e.getMessage()
            ));
        }
    }

    /**
     * Trigger ingestion for all active states.
     *
     * POST /api/admin/ingest-all
     */
    @PostMapping("/ingest-all")
    public ResponseEntity<Map<String, Object>> triggerAllIngestion() {
        log.info("Full ingestion triggered for all states");

        List<Map<String, Object>> results = ingestionService.getAdapters().keySet().stream()
                .map(stateCode -> {
                    try {
                        IngestionJob job = ingestionService.ingest(stateCode);
                        return jobToMap(job);
                    } catch (Exception e) {
                        return Map.<String, Object>of(
                                "stateCode", stateCode,
                                "status", "FAILED",
                                "error", e.getMessage()
                        );
                    }
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of(
                "message", "Ingestion completed for all states",
                "jobs", results
        ));
    }

    /**
     * List recent ingestion jobs.
     *
     * GET /api/admin/jobs
     */
    @GetMapping("/jobs")
    public ResponseEntity<List<Map<String, Object>>> getJobs() {
        List<Map<String, Object>> jobs = ingestionService.getRecentJobs().stream()
                .map(this::jobToMap)
                .collect(Collectors.toList());
        return ResponseEntity.ok(jobs);
    }

    /**
     * Get details for a specific job.
     *
     * GET /api/admin/jobs/1
     */
    @GetMapping("/jobs/{jobId}")
    public ResponseEntity<?> getJob(@PathVariable Long jobId) {
        return ingestionService.getJob(jobId)
                .map(job -> ResponseEntity.ok(jobToMap(job)))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * List available state adapters.
     *
     * GET /api/admin/adapters
     */
    @GetMapping("/adapters")
    public ResponseEntity<List<Map<String, String>>> getAdapters() {
        List<Map<String, String>> adapters = ingestionService.getAdapters().values().stream()
                .map(a -> Map.of(
                        "stateCode", a.getStateCode(),
                        "stateName", a.getStateName(),
                        "dataFormat", a.getDataFormat(),
                        "claimUrl", a.getClaimBaseUrl()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(adapters);
    }

    private Map<String, Object> jobToMap(IngestionJob job) {
        return Map.ofEntries(
                Map.entry("id", job.getId()),
                Map.entry("stateCode", job.getStateCode()),
                Map.entry("status", job.getStatus().name()),
                Map.entry("recordsProcessed", job.getRecordsProcessed()),
                Map.entry("recordsInserted", job.getRecordsInserted()),
                Map.entry("recordsUpdated", job.getRecordsUpdated()),
                Map.entry("recordsSkipped", job.getRecordsSkipped()),
                Map.entry("startedAt", job.getStartedAt() != null ? job.getStartedAt().toString() : ""),
                Map.entry("completedAt", job.getCompletedAt() != null ? job.getCompletedAt().toString() : ""),
                Map.entry("errorMessage", job.getErrorMessage() != null ? job.getErrorMessage() : "")
        );
    }
}
