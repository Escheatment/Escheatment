package com.escheatment.service;

import com.escheatment.adapter.StateAdapter;
import com.escheatment.model.IngestionJob;
import com.escheatment.model.StateConfig;
import com.escheatment.model.UnclaimedProperty;
import com.escheatment.repository.IngestionJobRepository;
import com.escheatment.repository.StateConfigRepository;
import com.escheatment.repository.UnclaimedPropertyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Orchestrates the data ingestion pipeline.
 * Finds the right StateAdapter for each state and processes records.
 */
@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final Map<String, StateAdapter> adapters;
    private final UnclaimedPropertyRepository propertyRepo;
    private final IngestionJobRepository jobRepo;
    private final StateConfigRepository stateConfigRepo;

    public IngestionService(List<StateAdapter> adapterList,
                            UnclaimedPropertyRepository propertyRepo,
                            IngestionJobRepository jobRepo,
                            StateConfigRepository stateConfigRepo) {
        // Build a map of state code -> adapter for quick lookup
        this.adapters = adapterList.stream()
                .collect(Collectors.toMap(StateAdapter::getStateCode, Function.identity()));
        this.propertyRepo = propertyRepo;
        this.jobRepo = jobRepo;
        this.stateConfigRepo = stateConfigRepo;

        log.info("Loaded {} state adapters: {}", adapters.size(), adapters.keySet());
    }

    /**
     * Run ingestion for a specific state.
     */
    public IngestionJob ingest(String stateCode) {
        String code = stateCode.toUpperCase();
        StateAdapter adapter = adapters.get(code);

        if (adapter == null) {
            throw new IllegalArgumentException("No adapter found for state: " + code
                    + ". Available: " + adapters.keySet());
        }

        IngestionJob job = new IngestionJob(code);
        job.markRunning();
        job = jobRepo.save(job);

        try {
            log.info("Starting ingestion for state: {}", code);
            List<UnclaimedProperty> records = adapter.fetchAndParse();
            log.info("Fetched {} records from {}", records.size(), code);

            saveRecords(records, job);

            job.markCompleted();
            log.info("Ingestion completed for {}: {} processed, {} inserted, {} updated, {} skipped",
                    code, job.getRecordsProcessed(), job.getRecordsInserted(),
                    job.getRecordsUpdated(), job.getRecordsSkipped());

            // Update state config
            updateStateConfig(code, job);

        } catch (Exception e) {
            log.error("Ingestion failed for state: {}", code, e);
            job.markFailed(e.getMessage());
        }

        return jobRepo.save(job);
    }

    /**
     * Save records with dedup logic.
     */
    @Transactional
    public void saveRecords(List<UnclaimedProperty> records, IngestionJob job) {
        int batchCount = 0;

        for (UnclaimedProperty record : records) {
            try {
                if (record.getDedupHash() == null || record.getDedupHash().isBlank()) {
                    job.incrementSkipped();
                    continue;
                }

                Optional<UnclaimedProperty> existing = propertyRepo.findByDedupHash(record.getDedupHash());

                if (existing.isPresent()) {
                    // Update existing record if source data changed
                    UnclaimedProperty ex = existing.get();
                    boolean changed = false;
                    if (record.getReportedAmount() != null && !record.getReportedAmount().equals(ex.getReportedAmount())) {
                        ex.setReportedAmount(record.getReportedAmount());
                        changed = true;
                    }
                    if (record.getAddressLine1() != null && !record.getAddressLine1().equals(ex.getAddressLine1())) {
                        ex.setAddressLine1(record.getAddressLine1());
                        changed = true;
                    }
                    if (changed) {
                        propertyRepo.save(ex);
                        job.incrementUpdated();
                    } else {
                        job.incrementSkipped();
                    }
                } else {
                    propertyRepo.save(record);
                    job.incrementInserted();
                }

                batchCount++;
                if (batchCount % 5000 == 0) {
                    log.info("Processed {} records...", batchCount);
                    propertyRepo.flush();
                }
            } catch (Exception e) {
                log.warn("Error processing record: {}", e.getMessage());
                job.incrementSkipped();
            }
        }
        propertyRepo.flush();
    }

    private void updateStateConfig(String stateCode, IngestionJob job) {
        Optional<StateConfig> config = stateConfigRepo.findById(stateCode);
        if (config.isPresent()) {
            StateConfig sc = config.get();
            sc.setLastIngestionAt(LocalDateTime.now());
            sc.setTotalRecords(propertyRepo.countBySourceState(stateCode));
            stateConfigRepo.save(sc);
        }
    }

    /**
     * Get all available state adapters.
     */
    public Map<String, StateAdapter> getAdapters() {
        return adapters;
    }

    /**
     * Get recent ingestion jobs.
     */
    public List<IngestionJob> getRecentJobs() {
        return jobRepo.findTop20ByOrderByStartedAtDesc();
    }

    public Optional<IngestionJob> getJob(Long jobId) {
        return jobRepo.findById(jobId);
    }
}
