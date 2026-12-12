package com.emergency.model.enums;

public enum SourceType {
    APP("App Request"),
    PHONE("Telephone Hotline");

    private final String displayName;

    SourceType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
