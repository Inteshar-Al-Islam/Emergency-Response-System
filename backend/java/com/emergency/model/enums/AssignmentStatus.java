package com.emergency.model.enums;

import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.Hospital;
import java.util.EnumSet;

/**
 * Vehicle dispatch assignment lifecycle states (distinct from EmergencyCase status).
 */
public enum AssignmentStatus {
    ASSIGNED("Assigned"),
    ACKNOWLEDGED("Acknowledged"),
    EN_ROUTE("En Route"),
    ARRIVED("Arrived"),
    PATIENT_PICKED_UP("Patient Picked Up"),
    HOSPITAL_ARRIVAL("Hospital Arrival"),
    COMPLETED("Completed"),
    REASSIGNED("Reassigned"),
    ABORTED("Aborted"),
    CANCELLED("Cancelled");

    private final String displayName;

    AssignmentStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isActive() {
        return EnumSet.of(ASSIGNED, ACKNOWLEDGED, EN_ROUTE, ARRIVED, PATIENT_PICKED_UP, HOSPITAL_ARRIVAL)
                .contains(this);
    }

    public boolean isReleased() {
        return !isActive();
    }

    public boolean canPersonnelReportInability() {
        return this == ASSIGNED || this == ACKNOWLEDGED || this == EN_ROUTE;
    }
}
