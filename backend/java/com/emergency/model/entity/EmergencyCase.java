package com.emergency.model.entity;

import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.SeverityLevel;
import com.emergency.model.enums.SourceType;
import java.time.Instant;

/**
 * Shared Emergency Case entity used identically by APP and PHONE intake workflows.
 */
public class EmergencyCase {
    private long caseId;
    private String caseCode;
    private Long requesterUserId;
    private Long operatorUserId;
    private SourceType sourceType;
    private String callerName;
    private String callerPhone;
    private String patientName;
    private Integer patientAge;
    private boolean requestedForOther;
    private EmergencyCategory emergencyCategory;
    private String conditionDescription;
    private int severityLevel;
    private OperationalZone operationalZone;
    private String location;
    private String landmark;
    private Long nearestNodeId;
    private String nearestNodeName;
    private CaseStatus caseStatus;
    private Long destinationHospitalId;
    private String destinationHospitalName;
    private boolean suspiciousFlagged;
    private String suspiciousFlagReason;
    private String cancellationReason;
    private RiskLevel requesterRiskLevel;
    private String assignedAmbulanceRegNumber;
    private Instant createdAt;
    private Instant updatedAt;

    public long getCaseId() {
        return caseId;
    }

    public void setCaseId(long caseId) {
        this.caseId = caseId;
    }

    public String getCaseCode() {
        return caseCode;
    }

    public void setCaseCode(String caseCode) {
        this.caseCode = caseCode;
    }

    public Long getRequesterUserId() {
        return requesterUserId;
    }

    public void setRequesterUserId(Long requesterUserId) {
        this.requesterUserId = requesterUserId;
    }

    public Long getOperatorUserId() {
        return operatorUserId;
    }

    public void setOperatorUserId(Long operatorUserId) {
        this.operatorUserId = operatorUserId;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SourceType sourceType) {
        this.sourceType = sourceType;
    }

    public String getCallerName() {
        return callerName;
    }

    public void setCallerName(String callerName) {
        this.callerName = callerName;
    }

    public String getCallerPhone() {
        return callerPhone;
    }

    public void setCallerPhone(String callerPhone) {
        this.callerPhone = callerPhone;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public Integer getPatientAge() {
        return patientAge;
    }

    public void setPatientAge(Integer patientAge) {
        this.patientAge = patientAge;
    }

    public boolean isRequestedForOther() {
        return requestedForOther;
    }

    public void setRequestedForOther(boolean requestedForOther) {
        this.requestedForOther = requestedForOther;
    }

    public EmergencyCategory getEmergencyCategory() {
        return emergencyCategory;
    }

    public void setEmergencyCategory(EmergencyCategory emergencyCategory) {
        this.emergencyCategory = emergencyCategory;
    }

    public String getConditionDescription() {
        return conditionDescription;
    }

    public void setConditionDescription(String conditionDescription) {
        this.conditionDescription = conditionDescription;
    }

    public int getSeverityLevel() {
        return severityLevel;
    }

    public void setSeverityLevel(int severityLevel) {
        this.severityLevel = severityLevel;
    }

    public OperationalZone getOperationalZone() {
        return operationalZone;
    }

    public void setOperationalZone(OperationalZone operationalZone) {
        this.operationalZone = operationalZone;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getLandmark() {
        return landmark;
    }

    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    public Long getNearestNodeId() {
        return nearestNodeId;
    }

    public void setNearestNodeId(Long nearestNodeId) {
        this.nearestNodeId = nearestNodeId;
    }

    public String getNearestNodeName() {
        return nearestNodeName;
    }

    public void setNearestNodeName(String nearestNodeName) {
        this.nearestNodeName = nearestNodeName;
    }

    public CaseStatus getCaseStatus() {
        return caseStatus;
    }

    public void setCaseStatus(CaseStatus caseStatus) {
        this.caseStatus = caseStatus;
    }

    public Long getDestinationHospitalId() {
        return destinationHospitalId;
    }

    public void setDestinationHospitalId(Long destinationHospitalId) {
        this.destinationHospitalId = destinationHospitalId;
    }

    public String getDestinationHospitalName() {
        return destinationHospitalName;
    }

    public void setDestinationHospitalName(String destinationHospitalName) {
        this.destinationHospitalName = destinationHospitalName;
    }

    public boolean isSuspiciousFlagged() {
        return suspiciousFlagged;
    }

    public void setSuspiciousFlagged(boolean suspiciousFlagged) {
        this.suspiciousFlagged = suspiciousFlagged;
    }

    public String getSuspiciousFlagReason() {
        return suspiciousFlagReason;
    }

    public void setSuspiciousFlagReason(String suspiciousFlagReason) {
        this.suspiciousFlagReason = suspiciousFlagReason;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }

    public RiskLevel getRequesterRiskLevel() {
        return requesterRiskLevel;
    }

    public void setRequesterRiskLevel(RiskLevel requesterRiskLevel) {
        this.requesterRiskLevel = requesterRiskLevel;
    }

    public String getAssignedAmbulanceRegNumber() {
        return assignedAmbulanceRegNumber;
    }

    public void setAssignedAmbulanceRegNumber(String assignedAmbulanceRegNumber) {
        this.assignedAmbulanceRegNumber = assignedAmbulanceRegNumber;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
