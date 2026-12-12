package com.emergency.model.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Persisted shortest-path route for an ambulance dispatch assignment.
 */
public class DispatchRoute {
    private long routeId;
    private long assignmentId;
    private long originNodeId;
    private String originNodeName;
    private long sceneNodeId;
    private String sceneNodeName;
    private Long hospitalNodeId;
    private String hospitalNodeName;
    private double totalDistanceKm;
    private double estimatedMinutes;
    private Instant computedAt;
    private List<DispatchRouteStep> steps = new ArrayList<>();

    public long getRouteId() {
        return routeId;
    }

    public void setRouteId(long routeId) {
        this.routeId = routeId;
    }

    public long getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(long assignmentId) {
        this.assignmentId = assignmentId;
    }

    public long getOriginNodeId() {
        return originNodeId;
    }

    public void setOriginNodeId(long originNodeId) {
        this.originNodeId = originNodeId;
    }

    public String getOriginNodeName() {
        return originNodeName;
    }

    public void setOriginNodeName(String originNodeName) {
        this.originNodeName = originNodeName;
    }

    public long getSceneNodeId() {
        return sceneNodeId;
    }

    public void setSceneNodeId(long sceneNodeId) {
        this.sceneNodeId = sceneNodeId;
    }

    public String getSceneNodeName() {
        return sceneNodeName;
    }

    public void setSceneNodeName(String sceneNodeName) {
        this.sceneNodeName = sceneNodeName;
    }

    public Long getHospitalNodeId() {
        return hospitalNodeId;
    }

    public void setHospitalNodeId(Long hospitalNodeId) {
        this.hospitalNodeId = hospitalNodeId;
    }

    public String getHospitalNodeName() {
        return hospitalNodeName;
    }

    public void setHospitalNodeName(String hospitalNodeName) {
        this.hospitalNodeName = hospitalNodeName;
    }

    public double getTotalDistanceKm() {
        return totalDistanceKm;
    }

    public void setTotalDistanceKm(double totalDistanceKm) {
        this.totalDistanceKm = totalDistanceKm;
    }

    public double getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public void setEstimatedMinutes(double estimatedMinutes) {
        this.estimatedMinutes = estimatedMinutes;
    }

    public Instant getComputedAt() {
        return computedAt;
    }

    public void setComputedAt(Instant computedAt) {
        this.computedAt = computedAt;
    }

    public List<DispatchRouteStep> getSteps() {
        return steps;
    }

    public void setSteps(List<DispatchRouteStep> steps) {
        this.steps = steps == null ? new ArrayList<>() : new ArrayList<>(steps);
    }

    public String formatPathSummary() {
        if (steps == null || steps.isEmpty()) {
            return (originNodeName != null ? originNodeName : "Origin")
                    + " -> " + (sceneNodeName != null ? sceneNodeName : "Scene")
                    + (hospitalNodeName != null ? " -> " + hospitalNodeName : "");
        }
        return steps.stream()
                .map(s -> s.getNodeName() != null ? s.getNodeName() : s.getNodeCode())
                .collect(Collectors.joining(" -> "));
    }
}
