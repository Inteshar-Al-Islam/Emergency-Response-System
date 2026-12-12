package com.emergency.model.enums;

public enum AmbulanceType {
    BASIC_LIFE_SUPPORT("Basic Life Support (BLS)"),
    ADVANCED_LIFE_SUPPORT("Advanced Life Support (ALS)"),
    ICU_CARDIAC("ICU / Cardiac Care"),
    PATIENT_TRANSPORT("Patient Transport");

    private final String displayName;

    AmbulanceType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
