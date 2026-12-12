package com.emergency.model.entity;

import com.emergency.model.enums.ReviewStatus;
import com.emergency.model.enums.RiskLevel;
import java.time.Instant;

public class AccountRisk {
    private long userId;
    private String userFullName;
    private String userPhone;
    private RiskLevel riskLevel;
    private int confirmedMisuseCount;
    private ReviewStatus reviewStatus;
    private Long lastReviewedBy;
    private String lastReviewedByName;
    private String restrictionReason;
    private Instant updatedAt;

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getUserFullName() {
        return userFullName;
    }

    public void setUserFullName(String userFullName) {
        this.userFullName = userFullName;
    }

    public String getUserPhone() {
        return userPhone;
    }

    public void setUserPhone(String userPhone) {
        this.userPhone = userPhone;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(RiskLevel riskLevel) {
        this.riskLevel = riskLevel;
    }

    public int getConfirmedMisuseCount() {
        return confirmedMisuseCount;
    }

    public void setConfirmedMisuseCount(int confirmedMisuseCount) {
        this.confirmedMisuseCount = confirmedMisuseCount;
    }

    public ReviewStatus getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(ReviewStatus reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public Long getLastReviewedBy() {
        return lastReviewedBy;
    }

    public void setLastReviewedBy(Long lastReviewedBy) {
        this.lastReviewedBy = lastReviewedBy;
    }

    public String getLastReviewedByName() {
        return lastReviewedByName;
    }

    public void setLastReviewedByName(String lastReviewedByName) {
        this.lastReviewedByName = lastReviewedByName;
    }

    public String getRestrictionReason() {
        return restrictionReason;
    }

    public void setRestrictionReason(String restrictionReason) {
        this.restrictionReason = restrictionReason;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
