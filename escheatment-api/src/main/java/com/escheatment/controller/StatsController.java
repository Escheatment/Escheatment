package com.escheatment.controller;

import com.escheatment.model.StateConfig;
import com.escheatment.repository.StateConfigRepository;
import com.escheatment.repository.UnclaimedPropertyRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Stats API — data coverage and platform health metrics.
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final UnclaimedPropertyRepository propertyRepo;
    private final StateConfigRepository stateConfigRepo;

    public StatsController(UnclaimedPropertyRepository propertyRepo,
                           StateConfigRepository stateConfigRepo) {
        this.propertyRepo = propertyRepo;
        this.stateConfigRepo = stateConfigRepo;
    }

    /**
     * Overall platform statistics.
     *
     * GET /api/stats
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("totalRecords", propertyRepo.count());

        BigDecimal totalAmount = propertyRepo.totalReportedAmount();
        stats.put("totalReportedAmount", totalAmount != null ? totalAmount : BigDecimal.ZERO);

        // Per-state counts
        List<Map<String, Object>> stateCounts = propertyRepo.countByState().stream()
                .map(row -> Map.<String, Object>of(
                        "state", row[0].toString(),
                        "count", ((Number) row[1]).longValue()
                ))
                .collect(Collectors.toList());
        stats.put("byState", stateCounts);

        // Per-property-type counts
        List<Map<String, Object>> typeCounts = propertyRepo.countByPropertyType().stream()
                .map(row -> Map.<String, Object>of(
                        "propertyType", row[0] != null ? row[0].toString() : "UNKNOWN",
                        "count", ((Number) row[1]).longValue()
                ))
                .collect(Collectors.toList());
        stats.put("byPropertyType", typeCounts);

        // State coverage info
        List<StateConfig> configs = stateConfigRepo.findAll();
        stats.put("activeStates", configs.stream().filter(StateConfig::isActive).count());
        stats.put("states", configs.stream().map(c -> {
            Map<String, Object> m = new HashMap<>();
            m.put("stateCode", c.getStateCode());
            m.put("stateName", c.getStateName());
            m.put("totalRecords", c.getTotalRecords());
            m.put("lastIngestion", c.getLastIngestionAt() != null ? c.getLastIngestionAt().toString() : null);
            m.put("active", c.isActive());
            m.put("claimUrl", c.getClaimBaseUrl());
            return m;
        }).collect(Collectors.toList()));

        return ResponseEntity.ok(stats);
    }
}
