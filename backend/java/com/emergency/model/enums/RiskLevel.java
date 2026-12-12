package com.emergency.model.enums;

public enum RiskLevel {
    GREEN("Green (Normal)"),
    YELLOW("Yellow (Review Required)"),
    RED("Red (Repeated Misuse Warning)"),
    SUSPENDED("Suspended (App Requests Restricted)");

    private final String displayName;

    RiskLevel(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
