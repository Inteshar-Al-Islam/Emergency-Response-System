package com.emergency.model.entity;

import com.emergency.model.enums.OperationalZone;
import java.time.Instant;

public class UserProfile {
    private long userId;
    private OperationalZone defaultZone;
    private String addressLine;
    private String landmarkNote;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private Instant updatedAt;

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public OperationalZone getDefaultZone() {
        return defaultZone;
    }

    public void setDefaultZone(OperationalZone defaultZone) {
        this.defaultZone = defaultZone;
    }

    public String getAddressLine() {
        return addressLine;
    }

    public void setAddressLine(String addressLine) {
        this.addressLine = addressLine;
    }

    public String getLandmarkNote() {
        return landmarkNote;
    }

    public void setLandmarkNote(String landmarkNote) {
        this.landmarkNote = landmarkNote;
    }

    public String getEmergencyContactName() {
        return emergencyContactName;
    }

    public void setEmergencyContactName(String emergencyContactName) {
        this.emergencyContactName = emergencyContactName;
    }

    public String getEmergencyContactPhone() {
        return emergencyContactPhone;
    }

    public void setEmergencyContactPhone(String emergencyContactPhone) {
        this.emergencyContactPhone = emergencyContactPhone;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
