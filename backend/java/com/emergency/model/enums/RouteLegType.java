package com.emergency.model.enums;

import com.emergency.model.entity.Hospital;

/**
 * Dispatch journey phase for each normalized shortest-path route step.
 */
public enum RouteLegType {
    TO_SCENE("To Scene"),
    TO_HOSPITAL("To Hospital");

    private final String displayName;

    RouteLegType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
