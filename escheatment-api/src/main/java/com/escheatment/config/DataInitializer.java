package com.escheatment.config;

import com.escheatment.adapter.StateAdapter;
import com.escheatment.model.StateConfig;
import com.escheatment.repository.StateConfigRepository;
import com.escheatment.repository.UnclaimedPropertyRepository;
import com.escheatment.service.IngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Initializes state configurations and loads sample data on first startup.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final StateConfigRepository stateConfigRepo;
    private final UnclaimedPropertyRepository propertyRepo;
    private final IngestionService ingestionService;
    private final List<StateAdapter> adapters;

    public DataInitializer(StateConfigRepository stateConfigRepo,
                           UnclaimedPropertyRepository propertyRepo,
                           IngestionService ingestionService,
                           List<StateAdapter> adapters) {
        this.stateConfigRepo = stateConfigRepo;
        this.propertyRepo = propertyRepo;
        this.ingestionService = ingestionService;
        this.adapters = adapters;
    }

    @Override
    public void run(String... args) {
        // Register state configs for each adapter
        for (StateAdapter adapter : adapters) {
            if (!stateConfigRepo.existsById(adapter.getStateCode())) {
                StateConfig config = new StateConfig(
                        adapter.getStateCode(),
                        adapter.getStateName(),
                        adapter.getClaimBaseUrl(),
                        adapter.getDataFormat(),
                        adapter.getClaimBaseUrl()
                );
                config.setAdapterClass(adapter.getClass().getName());
                config.setUpdateFrequency(adapter.getUpdateFrequency());
                stateConfigRepo.save(config);
                log.info("Registered state config: {} ({})", adapter.getStateName(), adapter.getStateCode());
            }
        }

        // Auto-load sample data if database is empty
        if (propertyRepo.count() == 0) {
            log.info("Database is empty — loading sample data for all states...");
            for (StateAdapter adapter : adapters) {
                try {
                    ingestionService.ingest(adapter.getStateCode());
                } catch (Exception e) {
                    log.error("Failed to load data for {}: {}", adapter.getStateCode(), e.getMessage());
                }
            }
            log.info("Sample data loaded. Total records: {}", propertyRepo.count());
        } else {
            log.info("Database already has {} records — skipping sample data load.", propertyRepo.count());
        }
    }
}
