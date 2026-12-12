package com.emergency.model.entity;

import java.time.Instant;

public class CaseStatusHistory {
    private long historyId;
    private long caseId;
    private String fromStatus;
    private String toStatus;
    private Integer fromSeverity;
    private Integer toSeverity;
    private long changedByUserId;
    private String changedByName;
    private String changeNote;
    private Instant changedAt;

    public long getHistoryId() {
        return historyId;
    }

    public void setHistoryId(long historyId) {
        this.historyId = historyId;
    }

    public long getCaseId() {
        return caseId;
    }

    public void setCaseId(long caseId) {
        this.caseId = caseId;
    }

    public String getFromStatus() {
        return fromStatus;
    }

    public void setFromStatus(String fromStatus) {
        this.fromStatus = fromStatus;
    }

    public String getToStatus() {
        return toStatus;
    }

    public void setToStatus(String toStatus) {
        this.toStatus = toStatus;
    }

    public Integer getFromSeverity() {
        return fromSeverity;
    }

    public void setFromSeverity(Integer fromSeverity) {
        this.fromSeverity = fromSeverity;
    }

    public Integer getToSeverity() {
        return toSeverity;
    }

    public void setToSeverity(Integer toSeverity) {
        this.toSeverity = toSeverity;
    }

    public long getChangedByUserId() {
        return changedByUserId;
    }

    public void setChangedByUserId(long changedByUserId) {
        this.changedByUserId = changedByUserId;
    }

    public String getChangedByName() {
        return changedByName;
    }

    public void setChangedByName(String changedByName) {
        this.changedByName = changedByName;
    }

    public String getChangeNote() {
        return changeNote;
    }

    public void setChangeNote(String changeNote) {
        this.changeNote = changeNote;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(Instant changedAt) {
        this.changedAt = changedAt;
    }
}
