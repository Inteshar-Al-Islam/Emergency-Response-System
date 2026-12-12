package com.emergency.model.enums;

import com.emergency.model.entity.Hospital;

/**
 * Classification of vertices in the Dhaka Control Center road network graph.
 */
public enum RoadNodeType {
    ZONE_HUB("Zone Hub"),
    INTERSECTION("Intersection"),
    HOSPITAL_GATE("Hospital Gate");

    private final String displayName;

    RoadNodeType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
