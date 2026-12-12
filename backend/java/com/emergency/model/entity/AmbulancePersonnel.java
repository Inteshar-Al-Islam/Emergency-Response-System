package com.emergency.model.entity;

import com.emergency.model.enums.EmploymentStatus;
import com.emergency.model.enums.QualificationLevel;
import java.time.Instant;

public class AmbulancePersonnel {
    private long personnelId;
    private long userId;
    private String fullName;
    private String employeeCode;
    private String contactNumber;
    private QualificationLevel qualificationLevel;
    private EmploymentStatus employmentStatus;
    private Instant createdAt;
    private Instant updatedAt;

    public long getPersonnelId() {
        return personnelId;
    }

    public void setPersonnelId(long personnelId) {
        this.personnelId = personnelId;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public QualificationLevel getQualificationLevel() {
        return qualificationLevel;
    }

    public void setQualificationLevel(QualificationLevel qualificationLevel) {
        this.qualificationLevel = qualificationLevel;
    }

    public EmploymentStatus getEmploymentStatus() {
        return employmentStatus;
    }

    public void setEmploymentStatus(EmploymentStatus employmentStatus) {
        this.employmentStatus = employmentStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        String name = fullName != null ? fullName : "User#" + userId;
        return name + " [" + employeeCode + "]";
    }
}
