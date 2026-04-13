package com.escheatment.model;

import java.math.BigDecimal;

/**
 * DTO returned by the search API — wraps an UnclaimedProperty record
 * with a confidence score from the matching engine.
 */
public class SearchResult {

    private Long id;
    private String firstName;
    private String middleName;
    private String lastName;
    private String fullNameRaw;
    private String city;
    private String state;
    private String zipCode;
    private String propertyType;
    private BigDecimal reportedAmount;
    private String holderName;
    private String sourceState;
    private String claimUrl;
    private double confidenceScore; // 0.0 - 1.0

    public SearchResult() {}

    public static SearchResult from(UnclaimedProperty record, double confidence) {
        SearchResult r = new SearchResult();
        r.id = record.getId();
        r.firstName = record.getFirstName();
        r.middleName = record.getMiddleName();
        r.lastName = record.getLastName();
        r.fullNameRaw = record.getFullNameRaw();
        r.city = record.getCity();
        r.state = record.getState();
        r.zipCode = record.getZipCode();
        r.propertyType = record.getPropertyType() != null ? record.getPropertyType().name() : "OTHER";
        r.reportedAmount = record.getReportedAmount();
        r.holderName = record.getHolderName();
        r.sourceState = record.getSourceState();
        r.claimUrl = record.getClaimUrl();
        r.confidenceScore = confidence;
        return r;
    }

    // --- Getters ---

    public Long getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getMiddleName() { return middleName; }
    public String getLastName() { return lastName; }
    public String getFullNameRaw() { return fullNameRaw; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getZipCode() { return zipCode; }
    public String getPropertyType() { return propertyType; }
    public BigDecimal getReportedAmount() { return reportedAmount; }
    public String getHolderName() { return holderName; }
    public String getSourceState() { return sourceState; }
    public String getClaimUrl() { return claimUrl; }
    public double getConfidenceScore() { return confidenceScore; }
}
