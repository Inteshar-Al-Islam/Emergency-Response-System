package com.emergency.model.enums;

public enum OperationalZone {
    DHAKA_METRO("Dhaka Metro"),
    MIRPUR("Mirpur"),
    SAVAR("Savar");

    private final String displayName;

    OperationalZone(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
