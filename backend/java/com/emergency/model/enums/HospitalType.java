package com.emergency.model.enums;

import com.emergency.model.entity.Hospital;

public enum HospitalType {
    GOVERNMENT("Government Hospital"),
    PRIVATE("Private Hospital"),
    TRAUMA_CENTER("Trauma Center"),
    CARDIAC_SPECIALTY("Cardiac Specialty"),
    GENERAL("General Hospital");

    private final String displayName;

    HospitalType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
