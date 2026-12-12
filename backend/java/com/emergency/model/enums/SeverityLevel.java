package com.emergency.model.enums;

/**
 * Operational severity scale (1 = Minor .. 5 = Critical) supporting human triage.
 */
public enum SeverityLevel {
    MINOR(1, "Minor", "Lower urgency"),
    LOW(2, "Low", "Routine review"),
    MODERATE(3, "Moderate", "Normal priority"),
    SERIOUS(4, "Serious", "High priority"),
    CRITICAL(5, "Critical", "Highest priority");

    private final int level;
    private final String label;
    private final String handlingGuidance;

    SeverityLevel(int level, String label, String handlingGuidance) {
        this.level = level;
        this.label = label;
        this.handlingGuidance = handlingGuidance;
    }

    public int getLevel() {
        return level;
    }

    public String getLabel() {
        return label;
    }

    public String getHandlingGuidance() {
        return handlingGuidance;
    }

    public String getDisplayText() {
        return level + " - " + label;
    }

    public static SeverityLevel fromLevel(int level) {
        for (SeverityLevel value : values()) {
            if (value.level == level) {
                return value;
            }
        }
        throw new IllegalArgumentException("Severity level must be between 1 and 5: " + level);
    }
}
