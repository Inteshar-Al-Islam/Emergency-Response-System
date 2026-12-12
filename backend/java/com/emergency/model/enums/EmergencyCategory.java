package com.emergency.model.enums;

public enum EmergencyCategory {
    CARDIAC("Cardiac Emergency"),
    TRAUMA_ACCIDENT("Trauma / Road Accident"),
    RESPIRATORY("Respiratory Distress"),
    STROKE_NEURO("Stroke / Neurological"),
    MATERNITY("Maternity / Obstetric"),
    PEDIATRIC("Pediatric Emergency"),
    BURN("Burn Injury"),
    GENERAL_MEDICAL("General Medical");

    private final String displayName;

    EmergencyCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
