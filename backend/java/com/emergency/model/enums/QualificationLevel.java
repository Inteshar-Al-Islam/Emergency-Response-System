package com.emergency.model.enums;

public enum QualificationLevel {
    BASIC_EMT("Basic EMT"),
    PARAMEDIC("Paramedic"),
    CRITICAL_CARE("Critical Care Paramedic");

    private final String displayName;

    QualificationLevel(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
