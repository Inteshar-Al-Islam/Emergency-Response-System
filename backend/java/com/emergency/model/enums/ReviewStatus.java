package com.emergency.model.enums;

public enum ReviewStatus {
    NONE("No Pending Review"),
    PENDING_REVIEW("Pending Review"),
    UNDER_INVESTIGATION("Under Investigation"),
    RESOLVED("Resolved");

    private final String displayName;

    ReviewStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
