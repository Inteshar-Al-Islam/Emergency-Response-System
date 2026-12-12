package com.emergency.model.entity;

import com.emergency.model.enums.TrafficStatus;

/**
 * Directed weighted road segment linking two vertices in the Dhaka road graph.
 */
public class RoadEdge {
    private long edgeId;
    private long fromNodeId;
    private String fromNodeName;
    private long toNodeId;
    private String toNodeName;
    private String roadName;
    private double distanceKm;
    private double travelTimeMinutes;
    private TrafficStatus trafficStatus;

    public long getEdgeId() {
        return edgeId;
    }

    public void setEdgeId(long edgeId) {
        this.edgeId = edgeId;
    }

    public long getFromNodeId() {
        return fromNodeId;
    }

    public void setFromNodeId(long fromNodeId) {
        this.fromNodeId = fromNodeId;
    }

    public String getFromNodeName() {
        return fromNodeName;
    }

    public void setFromNodeName(String fromNodeName) {
        this.fromNodeName = fromNodeName;
    }

    public long getToNodeId() {
        return toNodeId;
    }

    public void setToNodeId(long toNodeId) {
        this.toNodeId = toNodeId;
    }

    public String getToNodeName() {
        return toNodeName;
    }

    public void setToNodeName(String toNodeName) {
        this.toNodeName = toNodeName;
    }

    public String getRoadName() {
        return roadName;
    }

    public void setRoadName(String roadName) {
        this.roadName = roadName;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public double getTravelTimeMinutes() {
        return travelTimeMinutes;
    }

    public void setTravelTimeMinutes(double travelTimeMinutes) {
        this.travelTimeMinutes = travelTimeMinutes;
    }

    public TrafficStatus getTrafficStatus() {
        return trafficStatus;
    }

    public void setTrafficStatus(TrafficStatus trafficStatus) {
        this.trafficStatus = trafficStatus;
    }

    public boolean isPassable() {
        return trafficStatus == null || trafficStatus.isPassable();
    }

    public double effectiveTravelMinutes() {
        if (trafficStatus == null) {
            return travelTimeMinutes;
        }
        return travelTimeMinutes * trafficStatus.getTravelMultiplier();
    }
}
