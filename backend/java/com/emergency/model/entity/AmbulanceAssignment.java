package com.emergency.model.entity;

import com.emergency.model.enums.AmbulanceType;
import com.emergency.model.enums.AssignmentStatus;
import java.time.Instant;

public class AmbulanceAssignment {
    private long assignmentId;
    private long caseId;
    private String caseCode;
    private long ambulanceId;
    private String ambulanceRegistrationNumber;
    private AmbulanceType ambulanceType;
    private long dispatcherId;
    private String dispatcherName;
    private Long personnelId;
    private String personnelName;
    private Long destinationHospitalId;
    private String destinationHospitalName;
    private Instant assignedAt;
    private Instant acknowledgedAt;
    private Instant releasedAt;
    private AssignmentStatus assignmentStatus;
    private String releaseReason;

    public long getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(long assignmentId) {
        this.assignmentId = assignmentId;
    }

    public long getCaseId() {
        return caseId;
    }

    public void setCaseId(long caseId) {
        this.caseId = caseId;
    }

    public String getCaseCode() {
        return caseCode;
    }

    public void setCaseCode(String caseCode) {
        this.caseCode = caseCode;
    }

    public long getAmbulanceId() {
        return ambulanceId;
    }

    public void setAmbulanceId(long ambulanceId) {
        this.ambulanceId = ambulanceId;
    }

    public String getAmbulanceRegistrationNumber() {
        return ambulanceRegistrationNumber;
    }

    public void setAmbulanceRegistrationNumber(String ambulanceRegistrationNumber) {
        this.ambulanceRegistrationNumber = ambulanceRegistrationNumber;
    }

    public AmbulanceType getAmbulanceType() {
        return ambulanceType;
    }

    public void setAmbulanceType(AmbulanceType ambulanceType) {
        this.ambulanceType = ambulanceType;
    }

    public long getDispatcherId() {
        return dispatcherId;
    }

    public void setDispatcherId(long dispatcherId) {
        this.dispatcherId = dispatcherId;
    }

    public String getDispatcherName() {
        return dispatcherName;
    }

    public void setDispatcherName(String dispatcherName) {
        this.dispatcherName = dispatcherName;
    }

    public Long getPersonnelId() {
        return personnelId;
    }

    public void setPersonnelId(Long personnelId) {
        this.personnelId = personnelId;
    }

    public String getPersonnelName() {
        return personnelName;
    }

    public void setPersonnelName(String personnelName) {
        this.personnelName = personnelName;
    }

    public Long getDestinationHospitalId() {
        return destinationHospitalId;
    }

    public void setDestinationHospitalId(Long destinationHospitalId) {
        this.destinationHospitalId = destinationHospitalId;
    }

    public String getDestinationHospitalName() {
        return destinationHospitalName;
    }

    public void setDestinationHospitalName(String destinationHospitalName) {
        this.destinationHospitalName = destinationHospitalName;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(Instant assignedAt) {
        this.assignedAt = assignedAt;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public void setAcknowledgedAt(Instant acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }

    public Instant getReleasedAt() {
        return releasedAt;
    }

    public void setReleasedAt(Instant releasedAt) {
        this.releasedAt = releasedAt;
    }

    public AssignmentStatus getAssignmentStatus() {
        return assignmentStatus;
    }

    public void setAssignmentStatus(AssignmentStatus assignmentStatus) {
        this.assignmentStatus = assignmentStatus;
    }

    public String getReleaseReason() {
        return releaseReason;
    }

    public void setReleaseReason(String releaseReason) {
        this.releaseReason = releaseReason;
    }
}
