package com.emergency.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.emergency.config.AppContext;
import com.emergency.dao.auth.UserPreferenceDao.UserPreference;
import com.emergency.exception.BusinessRuleException;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.ReportSummary;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.support.TestDatabaseSupport;
import java.util.List;
import org.junit.jupiter.api.Test;

class ThemePreferenceAndReportTest {

    @Test
    void persistsPerUserThemeAndExposesAnalyticsAndCrewIssue() {
        try (AppContext ctx = new AppContext(TestDatabaseSupport.testConfig())) {
            ctx.getAuthenticationService().login("inteshar@gmail.com", "bubt1234");
            assertTrue(ctx.getUserService().findOwnPreferences().isEmpty());
            UserPreference initial = ctx.getUserService().getOwnPreferences();
            assertEquals("SOFT_TEAL", initial.themeName());
            assertFalse(initial.sidebarCollapsed());

            ctx.getUserService().saveOwnPreferences("DEEP_OCEAN", true);
            UserPreference saved = ctx.getUserService().findOwnPreferences().orElseThrow();
            assertEquals("DEEP_OCEAN", saved.themeName());
            assertTrue(saved.sidebarCollapsed());

            // Restore default for clean state
            ctx.getUserService().saveOwnPreferences("SOFT_TEAL", false);

            ReportSummary summary = ctx.getReportService().getOperationalSummary();
            assertTrue(summary.getTotalUsers() > 0);
            assertTrue(summary.getTotalCases() > 0);
            assertNotNull(summary.getCasesByCategory());
            assertNotNull(summary.getCasesByStatus());
            assertNotNull(summary.getDailyCaseVolume());
            ctx.getAuthenticationService().logout();

            // Verify personnel can log a vehicle issue and update vehicle condition between Out of Service and Available
            ctx.getAuthenticationService().login("crew2@gmail.com", "bubt1234");
            List<Ambulance> mine = ctx.getAmbulanceOperationService().getMyAssignedVehicles();
            if (!mine.isEmpty()) {
                Ambulance first = mine.get(0);
                if (first.getOperationalStatus() == AmbulanceStatus.AVAILABLE) {
                    ctx.getAmbulanceOperationService().reportVehicleIssue(
                            first.getAmbulanceId(), "Routine oxygen gauge calibration check", true);
                    Ambulance afterIssue = ctx.getAmbulanceOperationService().getMyAssignedVehicles().get(0);
                    assertEquals(AmbulanceStatus.OUT_OF_SERVICE, afterIssue.getOperationalStatus());
                    assertTrue(afterIssue.getNotes().contains("Routine oxygen gauge calibration check"));

                    assertThrows(BusinessRuleException.class, () ->
                            ctx.getAmbulanceOperationService().updateVehicleCondition(
                                    first.getAmbulanceId(), AmbulanceStatus.EN_ROUTE, "Invalid transition"));

                    ctx.getAmbulanceOperationService().updateVehicleCondition(
                            first.getAmbulanceId(), AmbulanceStatus.AVAILABLE, "Gauge replaced and unit ready");
                    Ambulance restored = ctx.getAmbulanceOperationService().getMyAssignedVehicles().get(0);
                    assertEquals(AmbulanceStatus.AVAILABLE, restored.getOperationalStatus());
                    assertTrue(restored.getNotes().contains("Gauge replaced and unit ready"));
                }
            }
            ctx.getAuthenticationService().logout();
        }
    }
}
