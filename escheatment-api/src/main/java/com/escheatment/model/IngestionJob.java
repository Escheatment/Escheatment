package com.escheatment.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ingestion_jobs")
public class IngestionJob {

    public enum Status {
        PENDING, RUNNING, COMPLETED, FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 2, nullable = false)
    private String stateCode;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private Status status;

    private long recordsProcessed;
    private long recordsInserted;
    private long recordsUpdated;
    private long recordsSkipped;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    // --- Constructors ---

    public IngestionJob() {}

    public IngestionJob(String stateCode) {
        this.stateCode = stateCode;
        this.status = Status.PENDING;
        this.startedAt = LocalDateTime.now();
    }

    // --- Convenience methods ---

    public void markRunning() {
        this.status = Status.RUNNING;
        this.startedAt = LocalDateTime.now();
    }

    public void markCompleted() {
        this.status = Status.COMPLETED;
        this.completedAt = LocalDateTime.now();
    }

    public void markFailed(String error) {
        this.status = Status.FAILED;
        this.errorMessage = error;
        this.completedAt = LocalDateTime.now();
    }

    public void incrementInserted() { this.recordsInserted++; this.recordsProcessed++; }
    public void incrementUpdated() { this.recordsUpdated++; this.recordsProcessed++; }
    public void incrementSkipped() { this.recordsSkipped++; this.recordsProcessed++; }

    // --- Getters and Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getStateCode() { return stateCode; }
    public void setStateCode(String stateCode) { this.stateCode = stateCode; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public long getRecordsProcessed() { return recordsProcessed; }
    public void setRecordsProcessed(long recordsProcessed) { this.recordsProcessed = recordsProcessed; }

    public long getRecordsInserted() { return recordsInserted; }
    public void setRecordsInserted(long recordsInserted) { this.recordsInserted = recordsInserted; }

    public long getRecordsUpdated() { return recordsUpdated; }
    public void setRecordsUpdated(long recordsUpdated) { this.recordsUpdated = recordsUpdated; }

    public long getRecordsSkipped() { return recordsSkipped; }
    public void setRecordsSkipped(long recordsSkipped) { this.recordsSkipped = recordsSkipped; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
