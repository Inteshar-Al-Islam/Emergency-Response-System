package com.emergency.model.entity;

import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.AmbulanceType;
import com.emergency.model.enums.OperationalZone;
import java.time.Instant;

public class Ambulance {
    private long ambulanceId;
    private String registrationNumber;
    private AmbulanceType ambulanceType;
    private OperationalZone operationalZone;
    private AmbulanceStatus operationalStatus;
    private Long assignedPersonnelId;
    private String assignedPersonnelName;
    private String assignedPersonnelEmployeeCode;
    private Long baseNodeId;
    private String baseNodeName;
    private String notes;
    private boolean activeStatus;
    private Instant createdAt;
    private Instant updatedAt;

    public long getAmbulanceId() {
        return ambulanceId;
    }

    public void setAmbulanceId(long ambulanceId) {
        this.ambulanceId = ambulanceId;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public AmbulanceType getAmbulanceType() {
        return ambulanceType;
    }

    public void setAmbulanceType(AmbulanceType ambulanceType) {
        this.ambulanceType = ambulanceType;
    }

    public OperationalZone getOperationalZone() {
        return operationalZone;
    }

    public void setOperationalZone(OperationalZone operationalZone) {
        this.operationalZone = operationalZone;
    }

    public AmbulanceStatus getOperationalStatus() {
        return operationalStatus;
    }

    public void setOperationalStatus(AmbulanceStatus operationalStatus) {
        this.operationalStatus = operationalStatus;
    }

    public Long getAssignedPersonnelId() {
        return assignedPersonnelId;
    }

    public void setAssignedPersonnelId(Long assignedPersonnelId) {
        this.assignedPersonnelId = assignedPersonnelId;
    }

    public String getAssignedPersonnelName() {
        return assignedPersonnelName;
    }

    public void setAssignedPersonnelName(String assignedPersonnelName) {
        this.assignedPersonnelName = assignedPersonnelName;
    }

    public String getAssignedPersonnelEmployeeCode() {
        return assignedPersonnelEmployeeCode;
    }

    public void setAssignedPersonnelEmployeeCode(String assignedPersonnelEmployeeCode) {
        this.assignedPersonnelEmployeeCode = assignedPersonnelEmployeeCode;
    }

    public Long getBaseNodeId() {
        return baseNodeId;
    }

    public void setBaseNodeId(Long baseNodeId) {
        this.baseNodeId = baseNodeId;
    }

    public String getBaseNodeName() {
        return baseNodeName;
    }

    public void setBaseNodeName(String baseNodeName) {
        this.baseNodeName = baseNodeName;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isActiveStatus() {
        return activeStatus;
    }

    public void setActiveStatus(boolean activeStatus) {
        this.activeStatus = activeStatus;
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

    public boolean isDispatchEligible() {
        return activeStatus && operationalStatus == AmbulanceStatus.AVAILABLE;
    }

    @Override
    public String toString() {
        return registrationNumber + " - " + (ambulanceType != null ? ambulanceType.getDisplayName() : "");
    }
}
