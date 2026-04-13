package com.escheatment.adapter;

import com.escheatment.model.UnclaimedProperty;

import java.util.List;

/**
 * Interface for per-state data connectors.
 *
 * Each state that we ingest data from gets its own adapter implementation.
 * The adapter knows how to:
 *   1. Download/fetch raw data from the state's portal
 *   2. Parse it into our unified UnclaimedProperty model
 *   3. Report its state code and update schedule
 *
 * Adding a new state = implementing this interface + registering as @Component.
 */
public interface StateAdapter {

    /**
     * Two-letter state code (e.g., "CA", "TX", "IL").
     */
    String getStateCode();

    /**
     * Human-readable state name.
     */
    String getStateName();

    /**
     * Fetch raw data from the state source and parse into records.
     * This is the main entry point called by IngestionService.
     */
    List<UnclaimedProperty> fetchAndParse();

    /**
     * URL to the state's unclaimed property search/claim portal.
     */
    String getClaimBaseUrl();

    /**
     * Data source format description.
     */
    default String getDataFormat() {
        return "CSV";
    }

    /**
     * How often this state's data typically updates.
     */
    default String getUpdateFrequency() {
        return "QUARTERLY";
    }
}
