package com.emergency.model.enums;

import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.User;

public enum RoleType {
    PUBLIC_USER("Public User"),
    CALL_OPERATOR("Call Operator"),
    DISPATCHER("Dispatcher"),
    AMBULANCE_PERSONNEL("Ambulance Personnel"),
    ADMIN("Admin");

    private final String displayName;

    RoleType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
