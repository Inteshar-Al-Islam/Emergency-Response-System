package com.emergency.model.enums;

public enum AmbulanceStatus {
    AVAILABLE("Available"),
    ASSIGNED("Assigned"),
    EN_ROUTE("En Route"),
    AT_SCENE("At Scene"),
    TRANSPORTING_PATIENT("Transporting Patient"),
    OUT_OF_SERVICE("Out of Service");

    private final String displayName;

    AmbulanceStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
