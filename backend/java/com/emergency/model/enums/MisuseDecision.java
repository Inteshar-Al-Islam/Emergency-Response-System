package com.emergency.model.enums;

public enum MisuseDecision {
    PENDING("Pending Investigation"),
    CONFIRMED_MISUSE("Confirmed Misuse"),
    UNCONFIRMED("Unconfirmed"),
    CLEARED("Cleared"),
    SUSPEND_APP("Suspend App Privileges");

    private final String displayName;

    MisuseDecision(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
