package com.emergency.model.entity;

import com.emergency.model.enums.RoleType;

public class Role {
    private long roleId;
    private RoleType roleType;
    private String description;

    public Role() {
    }

    public Role(long roleId, RoleType roleType, String description) {
        this.roleId = roleId;
        this.roleType = roleType;
        this.description = description;
    }

    public long getRoleId() {
        return roleId;
    }

    public void setRoleId(long roleId) {
        this.roleId = roleId;
    }

    public RoleType getRoleType() {
        return roleType;
    }

    public void setRoleType(RoleType roleType) {
        this.roleType = roleType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
