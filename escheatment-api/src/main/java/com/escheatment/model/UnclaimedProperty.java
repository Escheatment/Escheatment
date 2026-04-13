package com.escheatment.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "unclaimed_property_records", indexes = {
    @Index(name = "idx_last_first_state", columnList = "lastName, firstName, sourceState"),
    @Index(name = "idx_source_state", columnList = "sourceState"),
    @Index(name = "idx_dedup_hash", columnList = "dedupHash", unique = true),
    @Index(name = "idx_full_name_raw", columnList = "fullNameRaw"),
    @Index(name = "idx_last_name", columnList = "lastName")
})
public class UnclaimedProperty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100)
    private String firstName;

    @Column(length = 100)
    private String middleName;

    @Column(length = 100, nullable = false)
    private String lastName;

    @Column(length = 10)
    private String suffix;

    @Column(length = 255)
    private String fullNameRaw;

    @Column(length = 255)
    private String addressLine1;

    @Column(length = 255)
    private String addressLine2;

    @Column(length = 100)
    private String city;

    @Column(length = 2)
    private String state;

    @Column(length = 10)
    private String zipCode;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private PropertyType propertyType;

    @Column(length = 100)
    private String propertyTypeRaw;

    @Column(precision = 12, scale = 2)
    private BigDecimal reportedAmount;

    @Column(length = 255)
    private String holderName;

    @Column(length = 2, nullable = false)
    private String sourceState;

    @Column(length = 100)
    private String sourceRecordId;

    @Column(columnDefinition = "TEXT")
    private String claimUrl;

    @Column(nullable = false)
    private LocalDateTime ingestedAt;

    private LocalDateTime updatedAt;

    @Column(length = 64)
    private String dedupHash;

    // --- Constructors ---

    public UnclaimedProperty() {}

    // --- Lifecycle ---

    @PrePersist
    protected void onCreate() {
        ingestedAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // --- Getters and Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getMiddleName() { return middleName; }
    public void setMiddleName(String middleName) { this.middleName = middleName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getSuffix() { return suffix; }
    public void setSuffix(String suffix) { this.suffix = suffix; }

    public String getFullNameRaw() { return fullNameRaw; }
    public void setFullNameRaw(String fullNameRaw) { this.fullNameRaw = fullNameRaw; }

    public String getAddressLine1() { return addressLine1; }
    public void setAddressLine1(String addressLine1) { this.addressLine1 = addressLine1; }

    public String getAddressLine2() { return addressLine2; }
    public void setAddressLine2(String addressLine2) { this.addressLine2 = addressLine2; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getZipCode() { return zipCode; }
    public void setZipCode(String zipCode) { this.zipCode = zipCode; }

    public PropertyType getPropertyType() { return propertyType; }
    public void setPropertyType(PropertyType propertyType) { this.propertyType = propertyType; }

    public String getPropertyTypeRaw() { return propertyTypeRaw; }
    public void setPropertyTypeRaw(String propertyTypeRaw) { this.propertyTypeRaw = propertyTypeRaw; }

    public BigDecimal getReportedAmount() { return reportedAmount; }
    public void setReportedAmount(BigDecimal reportedAmount) { this.reportedAmount = reportedAmount; }

    public String getHolderName() { return holderName; }
    public void setHolderName(String holderName) { this.holderName = holderName; }

    public String getSourceState() { return sourceState; }
    public void setSourceState(String sourceState) { this.sourceState = sourceState; }

    public String getSourceRecordId() { return sourceRecordId; }
    public void setSourceRecordId(String sourceRecordId) { this.sourceRecordId = sourceRecordId; }

    public String getClaimUrl() { return claimUrl; }
    public void setClaimUrl(String claimUrl) { this.claimUrl = claimUrl; }

    public LocalDateTime getIngestedAt() { return ingestedAt; }
    public void setIngestedAt(LocalDateTime ingestedAt) { this.ingestedAt = ingestedAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getDedupHash() { return dedupHash; }
    public void setDedupHash(String dedupHash) { this.dedupHash = dedupHash; }
}
