package com.emergency.model.entity;

import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import java.util.Map;

/**
 * Privacy-minimized operational summary metrics and chart aggregates for Admin and Dispatcher analytics.
 */
public class ReportSummary {
    private int totalCases;
    private int activeCases;
    private int completedCases;
    private int cancelledCases;
    private int unavailableCases;
    private int awaitingDispatchCases;
    private int resolvedTodayCases;
    private int appCases;
    private int phoneCases;
    private int totalActiveAmbulances;
    private int availableAmbulances;
    private int dispatchedAmbulances;
    private int outOfServiceAmbulances;
    private int flaggedOrRedAccounts;
    private int suspendedAccounts;
    private int totalUsers;
    private int activeUsers;
    private int suspendedUsers;
    private int reviewQueueAccounts;
    private Map<OperationalZone, Integer> casesByZone;
    private Map<Integer, Integer> casesBySeverity;
    private Map<EmergencyCategory, Integer> casesByCategory;
    private Map<CaseStatus, Integer> casesByStatus;
    private Map<String, Integer> dailyCaseVolume;
    private Map<String, Integer> dailyCompletedVolume;

    public int getTotalCases() {
        return totalCases;
    }

    public void setTotalCases(int totalCases) {
        this.totalCases = totalCases;
    }

    public int getActiveCases() {
        return activeCases;
    }

    public void setActiveCases(int activeCases) {
        this.activeCases = activeCases;
    }

    public int getCompletedCases() {
        return completedCases;
    }

    public void setCompletedCases(int completedCases) {
        this.completedCases = completedCases;
    }

    public int getCancelledCases() {
        return cancelledCases;
    }

    public void setCancelledCases(int cancelledCases) {
        this.cancelledCases = cancelledCases;
    }

    public int getUnavailableCases() {
        return unavailableCases;
    }

    public void setUnavailableCases(int unavailableCases) {
        this.unavailableCases = unavailableCases;
    }

    public int getAppCases() {
        return appCases;
    }

    public void setAppCases(int appCases) {
        this.appCases = appCases;
    }

    public int getPhoneCases() {
        return phoneCases;
    }

    public void setPhoneCases(int phoneCases) {
        this.phoneCases = phoneCases;
    }

    public int getTotalActiveAmbulances() {
        return totalActiveAmbulances;
    }

    public void setTotalActiveAmbulances(int totalActiveAmbulances) {
        this.totalActiveAmbulances = totalActiveAmbulances;
    }

    public int getAvailableAmbulances() {
        return availableAmbulances;
    }

    public void setAvailableAmbulances(int availableAmbulances) {
        this.availableAmbulances = availableAmbulances;
    }

    public int getDispatchedAmbulances() {
        return dispatchedAmbulances;
    }

    public void setDispatchedAmbulances(int dispatchedAmbulances) {
        this.dispatchedAmbulances = dispatchedAmbulances;
    }

    public int getOutOfServiceAmbulances() {
        return outOfServiceAmbulances;
    }

    public void setOutOfServiceAmbulances(int outOfServiceAmbulances) {
        this.outOfServiceAmbulances = outOfServiceAmbulances;
    }

    public int getFlaggedOrRedAccounts() {
        return flaggedOrRedAccounts;
    }

    public void setFlaggedOrRedAccounts(int flaggedOrRedAccounts) {
        this.flaggedOrRedAccounts = flaggedOrRedAccounts;
    }

    public int getSuspendedAccounts() {
        return suspendedAccounts;
    }

    public void setSuspendedAccounts(int suspendedAccounts) {
        this.suspendedAccounts = suspendedAccounts;
    }

    public Map<OperationalZone, Integer> getCasesByZone() {
        return casesByZone;
    }

    public void setCasesByZone(Map<OperationalZone, Integer> casesByZone) {
        this.casesByZone = casesByZone;
    }

    public Map<Integer, Integer> getCasesBySeverity() {
        return casesBySeverity;
    }

    public void setCasesBySeverity(Map<Integer, Integer> casesBySeverity) {
        this.casesBySeverity = casesBySeverity;
    }

    public int getAwaitingDispatchCases() {
        return awaitingDispatchCases;
    }

    public void setAwaitingDispatchCases(int awaitingDispatchCases) {
        this.awaitingDispatchCases = awaitingDispatchCases;
    }

    public int getResolvedTodayCases() {
        return resolvedTodayCases;
    }

    public void setResolvedTodayCases(int resolvedTodayCases) {
        this.resolvedTodayCases = resolvedTodayCases;
    }

    public int getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(int totalUsers) {
        this.totalUsers = totalUsers;
    }

    public int getActiveUsers() {
        return activeUsers;
    }

    public void setActiveUsers(int activeUsers) {
        this.activeUsers = activeUsers;
    }

    public int getSuspendedUsers() {
        return suspendedUsers;
    }

    public void setSuspendedUsers(int suspendedUsers) {
        this.suspendedUsers = suspendedUsers;
    }

    public int getReviewQueueAccounts() {
        return reviewQueueAccounts;
    }

    public void setReviewQueueAccounts(int reviewQueueAccounts) {
        this.reviewQueueAccounts = reviewQueueAccounts;
    }

    public Map<EmergencyCategory, Integer> getCasesByCategory() {
        return casesByCategory;
    }

    public void setCasesByCategory(Map<EmergencyCategory, Integer> casesByCategory) {
        this.casesByCategory = casesByCategory;
    }

    public Map<CaseStatus, Integer> getCasesByStatus() {
        return casesByStatus;
    }

    public void setCasesByStatus(Map<CaseStatus, Integer> casesByStatus) {
        this.casesByStatus = casesByStatus;
    }

    public Map<String, Integer> getDailyCaseVolume() {
        return dailyCaseVolume;
    }

    public void setDailyCaseVolume(Map<String, Integer> dailyCaseVolume) {
        this.dailyCaseVolume = dailyCaseVolume;
    }

    public Map<String, Integer> getDailyCompletedVolume() {
        return dailyCompletedVolume;
    }

    public void setDailyCompletedVolume(Map<String, Integer> dailyCompletedVolume) {
        this.dailyCompletedVolume = dailyCompletedVolume;
    }
}
