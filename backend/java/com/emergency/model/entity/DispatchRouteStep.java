package com.emergency.model.entity;

import com.emergency.model.enums.RouteLegType;

/**
 * Atomic step row (1NF/2NF/3NF) inside a computed Dijkstra shortest-path dispatch route.
 */
public class DispatchRouteStep {
    private long routeId;
    private int stepOrder;
    private RouteLegType legType;
    private long nodeId;
    private String nodeCode;
    private String nodeName;
    private double cumulativeDistanceKm;
    private double cumulativeMinutes;

    public long getRouteId() {
        return routeId;
    }

    public void setRouteId(long routeId) {
        this.routeId = routeId;
    }

    public int getStepOrder() {
        return stepOrder;
    }

    public void setStepOrder(int stepOrder) {
        this.stepOrder = stepOrder;
    }

    public RouteLegType getLegType() {
        return legType;
    }

    public void setLegType(RouteLegType legType) {
        this.legType = legType;
    }

    public long getNodeId() {
        return nodeId;
    }

    public void setNodeId(long nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public double getCumulativeDistanceKm() {
        return cumulativeDistanceKm;
    }

    public void setCumulativeDistanceKm(double cumulativeDistanceKm) {
        this.cumulativeDistanceKm = cumulativeDistanceKm;
    }

    public double getCumulativeMinutes() {
        return cumulativeMinutes;
    }

    public void setCumulativeMinutes(double cumulativeMinutes) {
        this.cumulativeMinutes = cumulativeMinutes;
    }
}
