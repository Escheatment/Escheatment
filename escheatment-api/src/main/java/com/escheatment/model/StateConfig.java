package com.escheatment.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "state_configurations")
public class StateConfig {

    @Id
    @Column(length = 2)
    private String stateCode;

    @Column(length = 50, nullable = false)
    private String stateName;

    @Column(columnDefinition = "TEXT")
    private String dataSourceUrl;

    @Column(length = 20)
    private String dataFormat; // CSV, HTML, API, PDF

    @Column(length = 150)
    private String adapterClass;

    @Column(length = 20)
    private String updateFrequency; // DAILY, WEEKLY, MONTHLY, QUARTERLY

    private LocalDateTime lastIngestionAt;

    private long totalRecords;

    private boolean active;

    @Column(columnDefinition = "TEXT")
    private String claimBaseUrl;

    // --- Constructors ---

    public StateConfig() {}

    public StateConfig(String stateCode, String stateName, String dataSourceUrl,
                       String dataFormat, String claimBaseUrl) {
        this.stateCode = stateCode;
        this.stateName = stateName;
        this.dataSourceUrl = dataSourceUrl;
        this.dataFormat = dataFormat;
        this.claimBaseUrl = claimBaseUrl;
        this.active = true;
        this.updateFrequency = "QUARTERLY";
    }

    // --- Getters and Setters ---

    public String getStateCode() { return stateCode; }
    public void setStateCode(String stateCode) { this.stateCode = stateCode; }

    public String getStateName() { return stateName; }
    public void setStateName(String stateName) { this.stateName = stateName; }

    public String getDataSourceUrl() { return dataSourceUrl; }
    public void setDataSourceUrl(String dataSourceUrl) { this.dataSourceUrl = dataSourceUrl; }

    public String getDataFormat() { return dataFormat; }
    public void setDataFormat(String dataFormat) { this.dataFormat = dataFormat; }

    public String getAdapterClass() { return adapterClass; }
    public void setAdapterClass(String adapterClass) { this.adapterClass = adapterClass; }

    public String getUpdateFrequency() { return updateFrequency; }
    public void setUpdateFrequency(String updateFrequency) { this.updateFrequency = updateFrequency; }

    public LocalDateTime getLastIngestionAt() { return lastIngestionAt; }
    public void setLastIngestionAt(LocalDateTime lastIngestionAt) { this.lastIngestionAt = lastIngestionAt; }

    public long getTotalRecords() { return totalRecords; }
    public void setTotalRecords(long totalRecords) { this.totalRecords = totalRecords; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getClaimBaseUrl() { return claimBaseUrl; }
    public void setClaimBaseUrl(String claimBaseUrl) { this.claimBaseUrl = claimBaseUrl; }
}
