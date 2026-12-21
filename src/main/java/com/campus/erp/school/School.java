package com.campus.erp.school;

import com.campus.erp.identity.RecordStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "schools")
public class School {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SchoolLevel level;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecordStatus status;

    @Column(name = "time_zone", nullable = false)
    private String timeZone;

    @Column(name = "refund_approval_limit", nullable = false)
    private BigDecimal refundApprovalLimit;

    @Column(name = "loan_days", nullable = false)
    private Integer loanDays;

    @Column(name = "fine_per_day", nullable = false)
    private BigDecimal finePerDay;

    @Column(name = "location_sharing", nullable = false)
    private boolean locationSharing = true;

    @Column(name = "location_retention_days", nullable = false)
    private Integer locationRetentionDays = 30;

    @Column(name = "map_tile_url")
    private String mapTileUrl;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (refundApprovalLimit == null) {
            refundApprovalLimit = BigDecimal.ZERO;
        }
        if (loanDays == null) {
            loanDays = 14;
        }
        if (finePerDay == null) {
            finePerDay = BigDecimal.ONE;
        }
        if (locationRetentionDays == null) {
            locationRetentionDays = 30;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public SchoolLevel getLevel() {
        return level;
    }

    public void setLevel(SchoolLevel level) {
        this.level = level;
    }

    public RecordStatus getStatus() {
        return status;
    }

    public void setStatus(RecordStatus status) {
        this.status = status;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public void setTimeZone(String timeZone) {
        this.timeZone = timeZone;
    }

    public BigDecimal getRefundApprovalLimit() {
        return refundApprovalLimit;
    }

    public void setRefundApprovalLimit(BigDecimal refundApprovalLimit) {
        this.refundApprovalLimit = refundApprovalLimit;
    }

    public Integer getLoanDays() {
        return loanDays;
    }

    public void setLoanDays(Integer loanDays) {
        this.loanDays = loanDays;
    }

    public BigDecimal getFinePerDay() {
        return finePerDay;
    }

    public void setFinePerDay(BigDecimal finePerDay) {
        this.finePerDay = finePerDay;
    }

    public boolean isLocationSharing() {
        return locationSharing;
    }

    public void setLocationSharing(boolean locationSharing) {
        this.locationSharing = locationSharing;
    }

    public Integer getLocationRetentionDays() {
        return locationRetentionDays;
    }

    public void setLocationRetentionDays(Integer locationRetentionDays) {
        this.locationRetentionDays = locationRetentionDays;
    }

    public String getMapTileUrl() {
        return mapTileUrl;
    }

    public void setMapTileUrl(String mapTileUrl) {
        this.mapTileUrl = mapTileUrl;
    }
}
