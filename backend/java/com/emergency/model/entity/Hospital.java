package com.emergency.model.entity;

import com.emergency.model.enums.HospitalType;
import com.emergency.model.enums.OperationalZone;
import java.time.Instant;

public class Hospital {
    private long hospitalId;
    private String hospitalName;
    private OperationalZone operationalZone;
    private String address;
    private String contactNumber;
    private HospitalType hospitalType;
    private boolean activeStatus;
    private Instant createdAt;
    private Instant updatedAt;

    public long getHospitalId() {
        return hospitalId;
    }

    public void setHospitalId(long hospitalId) {
        this.hospitalId = hospitalId;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public void setHospitalName(String hospitalName) {
        this.hospitalName = hospitalName;
    }

    public OperationalZone getOperationalZone() {
        return operationalZone;
    }

    public void setOperationalZone(OperationalZone operationalZone) {
        this.operationalZone = operationalZone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public HospitalType getHospitalType() {
        return hospitalType;
    }

    public void setHospitalType(HospitalType hospitalType) {
        this.hospitalType = hospitalType;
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

    @Override
    public String toString() {
        String zoneLabel = operationalZone != null ? operationalZone.getDisplayName() : "";
        return hospitalName + " (" + zoneLabel + ")";
    }
}
