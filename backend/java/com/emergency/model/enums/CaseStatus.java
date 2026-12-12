package com.emergency.model.enums;

import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.Hospital;
import java.util.EnumSet;
import java.util.Set;

/**
 * Authoritative emergency case lifecycle states and valid transitions.
 */
public enum CaseStatus {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    AMBULANCE_ASSIGNED("Ambulance Assigned"),
    EN_ROUTE("En Route"),
    ARRIVED("Arrived"),
    PATIENT_PICKED_UP("Patient Picked Up"),
    HOSPITAL_ARRIVAL("Hospital Arrival"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    UNAVAILABLE("Unavailable");

    private final String displayName;

    CaseStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED;
    }

    public boolean isPublicCancelAllowed() {
        return this == SUBMITTED || this == UNDER_REVIEW || this == AMBULANCE_ASSIGNED;
    }

    public boolean isPendingQueueStatus() {
        return this == SUBMITTED || this == UNDER_REVIEW || this == UNAVAILABLE;
    }

    public boolean isEligibleForDispatch() {
        return this == SUBMITTED || this == UNDER_REVIEW || this == UNAVAILABLE;
    }

    public boolean isEligibleForReassignment() {
        return this == AMBULANCE_ASSIGNED || this == EN_ROUTE;
    }

    public boolean canTransitionTo(CaseStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case SUBMITTED -> EnumSet.of(UNDER_REVIEW, AMBULANCE_ASSIGNED, CANCELLED).contains(target);
            case UNDER_REVIEW -> EnumSet.of(AMBULANCE_ASSIGNED, UNAVAILABLE, CANCELLED).contains(target);
            case UNAVAILABLE -> EnumSet.of(UNDER_REVIEW, AMBULANCE_ASSIGNED, CANCELLED).contains(target);
            case AMBULANCE_ASSIGNED -> EnumSet.of(EN_ROUTE, UNDER_REVIEW, AMBULANCE_ASSIGNED, CANCELLED).contains(target);
            case EN_ROUTE -> EnumSet.of(ARRIVED, UNDER_REVIEW, AMBULANCE_ASSIGNED).contains(target);
            case ARRIVED -> target == PATIENT_PICKED_UP;
            case PATIENT_PICKED_UP -> target == HOSPITAL_ARRIVAL;
            case HOSPITAL_ARRIVAL -> target == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    public static Set<CaseStatus> activeStatuses() {
        return EnumSet.of(
                SUBMITTED,
                UNDER_REVIEW,
                UNAVAILABLE,
                AMBULANCE_ASSIGNED,
                EN_ROUTE,
                ARRIVED,
                PATIENT_PICKED_UP,
                HOSPITAL_ARRIVAL
        );
    }
}
