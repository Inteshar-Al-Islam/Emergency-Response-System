package com.emergency.model.enums;

/**
 * Real-time road segment traffic condition affecting Dijkstra edge traversal cost.
 */
public enum TrafficStatus {
    CLEAR("Clear", 1.00),
    MODERATE("Moderate", 1.35),
    CONGESTED("Congested", 1.85),
    BLOCKED("Blocked", Double.POSITIVE_INFINITY);

    private final String displayName;
    private final double travelMultiplier;

    TrafficStatus(String displayName, double travelMultiplier) {
        this.displayName = displayName;
        this.travelMultiplier = travelMultiplier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getTravelMultiplier() {
        return travelMultiplier;
    }

    public boolean isPassable() {
        return this != BLOCKED;
    }
}
