package com.emergency.service;

import com.emergency.config.AppContext;
import com.emergency.exception.AuthenticationException;
import com.emergency.exception.AuthorizationException;
import com.emergency.exception.BusinessRuleException;
import com.emergency.model.entity.AccountRisk;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.AmbulanceAssignment;
import com.emergency.model.entity.AmbulancePersonnel;
import com.emergency.model.entity.CaseStatusHistory;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.User;
import com.emergency.model.enums.AccountStatus;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.AmbulanceType;
import com.emergency.model.enums.AssignmentStatus;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.MisuseDecision;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.QualificationLevel;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.RoleType;
import com.emergency.model.enums.SourceType;
import com.emergency.service.intake.EmergencyService.AppRequestCommand;
import com.emergency.service.intake.TelephoneRegistrationService.PhoneCaseCommand;
import com.emergency.support.TestDatabaseSupport;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowIntegrationTest {

    private final List<Long> createdCaseIds = new ArrayList<>();
    private final List<Long> createdAmbulanceIds = new ArrayList<>();
    private final List<Long> createdPersonnelIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    private String uniqueTag() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private String uniquePhone() {
        return "019" + String.format("%08d", Math.abs(UUID.randomUUID().hashCode()) % 100_000_000);
    }

    @AfterEach
    void cleanupSyntheticTestRows() {
        AppContext cleanupCtx = new AppContext(TestDatabaseSupport.testConfig());
        cleanupCtx.getTransactionManager().inTransactionVoid(conn -> {
            for (Long caseId : createdCaseIds) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM misuse_records WHERE case_id = ?")) {
                    ps.setLong(1, caseId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM ambulance_assignments WHERE case_id = ?")) {
                    ps.setLong(1, caseId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM emergency_cases WHERE case_id = ?")) {
                    ps.setLong(1, caseId);
                    ps.executeUpdate();
                }
            }
            for (Long ambId : createdAmbulanceIds) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM ambulances WHERE ambulance_id = ?")) {
                    ps.setLong(1, ambId);
                    ps.executeUpdate();
                }
            }
            for (Long pId : createdPersonnelIds) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM ambulance_personnel WHERE personnel_id = ?")) {
                    ps.setLong(1, pId);
                    ps.executeUpdate();
                }
            }
            for (Long uId : createdUserIds) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM misuse_records WHERE user_id = ?")) {
                    ps.setLong(1, uId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM audit_logs WHERE actor_user_id = ? OR (entity_type = 'USER' AND entity_id = ?)")) {
                    ps.setLong(1, uId);
                    ps.setLong(2, uId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM users WHERE user_id = ?")) {
                    ps.setLong(1, uId);
                    ps.executeUpdate();
                }
            }
        });
    }

    @Test
    void authenticationAndAuthorizationBoundariesEnforced() {
        AppContext ctx = new AppContext(TestDatabaseSupport.testConfig());
        String tag = uniqueTag();
        String phone = uniquePhone();
        String email = "pub_" + tag + "@gmail.com";

        User pub = ctx.getAuthenticationService().registerPublicUser(
                "Test Citizen " + tag, phone, email, "CitizenPass@123",
                OperationalZone.DHAKA_METRO, "Road 5, Dhanmondi", "Near Mosque", "ICE Name", "01799000111");
        createdUserIds.add(pub.getUserId());

        assertThrows(AuthenticationException.class,
                () -> ctx.getAuthenticationService().login(email, "WrongPass@123"));

        ctx.getAuthenticationService().login(email, "CitizenPass@123");
        assertThrows(AuthorizationException.class, () -> ctx.getEmergencyPriorityService().getPrioritizedPendingQueue());
        assertThrows(AuthorizationException.class, () -> ctx.getAccountRiskService().listMisuseRecords(null));
        assertThrows(AuthorizationException.class,
                () -> ctx.getDispatchService().assignAmbulance(1L, 1L, null, "Unauthorized"));
        ctx.getAuthenticationService().logout();
        assertTrue(ctx.getSessionContext().getCurrentUser().isEmpty());

        // Admin creates staff, then deactivates them -> login must be blocked
        AppContext adminCtx = new AppContext(TestDatabaseSupport.testConfig());
        adminCtx.getAuthenticationService().login("shaharia@gmail.com", "bubt1234");
        String staffEmail = "op_" + tag + "@gmail.com";
        User staff = adminCtx.getUserService().createStaffUser(
                "Temp Operator " + tag, uniquePhone(), staffEmail, "StaffPass@123",
                RoleType.CALL_OPERATOR, null, null);
        createdUserIds.add(staff.getUserId());

        adminCtx.getUserService().setAccountStatus(staff.getUserId(), AccountStatus.DEACTIVATED, "End of rotation");
        assertThrows(AuthenticationException.class,
                () -> ctx.getAuthenticationService().login(staffEmail, "StaffPass@123"));
    }

    @Test
    void fullSharedQueueDispatchReassignInabilityAndLifecyclePersistence() {
        AppContext adminCtx = new AppContext(TestDatabaseSupport.testConfig());
        adminCtx.getAuthenticationService().login("shaharia@gmail.com", "bubt1234");

        String tag = uniqueTag();
        User crewUser = adminCtx.getUserService().createStaffUser(
                "Test Crew " + tag, uniquePhone(), "crew_" + tag + "@gmail.com", "CrewPass@123",
                RoleType.AMBULANCE_PERSONNEL, "EMP-" + tag, QualificationLevel.CRITICAL_CARE);
        createdUserIds.add(crewUser.getUserId());

        AmbulancePersonnel personnel = adminCtx.getAmbulanceService().listPersonnel(true).stream()
                .filter(p -> p.getUserId() == crewUser.getUserId())
                .findFirst()
                .orElseThrow();
        createdPersonnelIds.add(personnel.getPersonnelId());

        Ambulance amb1 = adminCtx.getAmbulanceService().createAmbulance(
                "TST-1-" + tag, AmbulanceType.ICU_CARDIAC, OperationalZone.MIRPUR,
                personnel.getPersonnelId(), "Test unit 1");
        Ambulance amb2 = adminCtx.getAmbulanceService().createAmbulance(
                "TST-2-" + tag, AmbulanceType.ADVANCED_LIFE_SUPPORT, OperationalZone.MIRPUR,
                personnel.getPersonnelId(), "Test unit 2");
        createdAmbulanceIds.add(amb1.getAmbulanceId());
        createdAmbulanceIds.add(amb2.getAmbulanceId());

        // 1. Public User submits APP request
        AppContext pubCtx = new AppContext(TestDatabaseSupport.testConfig());
        pubCtx.getAuthenticationService().login("tanvir@gmail.com", "bubt1234");
        EmergencyCase appCase = pubCtx.getEmergencyService().createAppRequest(new AppRequestCommand(
                "Tanvir Ahmed", "01811111101", "Test Patient " + tag, 55, true,
                EmergencyCategory.CARDIAC, "Acute chest pain " + tag, 3,
                OperationalZone.MIRPUR, "House 22, Block D " + tag, "Opposite Mirpur Stadium", 3L));
        createdCaseIds.add(appCase.getCaseId());
        assertEquals(SourceType.APP, appCase.getSourceType());
        assertEquals(CaseStatus.SUBMITTED, appCase.getCaseStatus());
        assertEquals(3L, appCase.getDestinationHospitalId());

        // Rapid duplicate submission at same location must be blocked
        assertThrows(BusinessRuleException.class, () -> pubCtx.getEmergencyService().createAppRequest(
                new AppRequestCommand("Tanvir Ahmed", "01811111101", "Test Patient " + tag, 55, true,
                        EmergencyCategory.CARDIAC, "Duplicate click", 3,
                        OperationalZone.MIRPUR, "House 22, Block D " + tag, "Opposite Mirpur Stadium")));

        // 2. Call Operator registers PHONE case (without app account)
        AppContext opCtx = new AppContext(TestDatabaseSupport.testConfig());
        opCtx.getAuthenticationService().login("biplob@gmail.com", "bubt1234");
        String callerPhone = uniquePhone();
        EmergencyCase phoneCase = opCtx.getTelephoneRegistrationService().registerTelephoneCase(
                new PhoneCaseCommand("Caller " + tag, callerPhone, "Highway Victim " + tag, 32, true,
                        EmergencyCategory.TRAUMA_ACCIDENT, "Head injury " + tag, 5,
                        OperationalZone.SAVAR, "Savar Bus Stand " + tag, "Near Overbridge",
                        false, null, false));
        createdCaseIds.add(phoneCase.getCaseId());
        assertNull(phoneCase.getRequesterUserId());
        assertEquals(SourceType.PHONE, phoneCase.getSourceType());

        // Both APP and PHONE cases appear in shared prioritized queue
        AppContext dispCtx = new AppContext(TestDatabaseSupport.testConfig());
        dispCtx.getAuthenticationService().login("inteshar@gmail.com", "bubt1234");
        List<EmergencyCase> queue = dispCtx.getEmergencyPriorityService().getPrioritizedPendingQueue();
        assertTrue(queue.stream().anyMatch(c -> c.getCaseId() == appCase.getCaseId()));
        assertTrue(queue.stream().anyMatch(c -> c.getCaseId() == phoneCase.getCaseId()));

        // Dispatcher adjusts APP case severity 3 -> 5
        dispCtx.getEmergencyPriorityService().adjustOperationalSeverity(
                appCase.getCaseId(), 5, "Escalated due to radiating chest pain");

        // Dispatcher cannot override the user's selected destination hospital
        assertThrows(BusinessRuleException.class, () -> dispCtx.getDispatchService().assignAmbulance(
                appCase.getCaseId(), amb1.getAmbulanceId(), 1L, "Attempted override"));

        // Dispatcher assigns amb1 to appCase keeping user's selected hospital (3L)
        AmbulanceAssignment a1 = dispCtx.getDispatchService().assignAmbulance(
                appCase.getCaseId(), amb1.getAmbulanceId(), 3L, "Dispatching ICU unit");
        assertEquals(AssignmentStatus.ASSIGNED, a1.getAssignmentStatus());

        // Dispatcher reassigns appCase from amb1 to amb2
        AmbulanceAssignment a2 = dispCtx.getDispatchService().reassignAmbulance(
                appCase.getCaseId(), amb2.getAmbulanceId(), 3L, "Closer unit available");
        assertEquals(amb2.getAmbulanceId(), a2.getAmbulanceId());

        // Crew logs in, sees a2, acknowledges, goes EN_ROUTE, then reports inability on a2 -> case back to UNDER_REVIEW
        AppContext crewCtx = new AppContext(TestDatabaseSupport.testConfig());
        crewCtx.getAuthenticationService().login("crew_" + tag + "@gmail.com", "CrewPass@123");
        assertTrue(crewCtx.getAmbulanceOperationService().getMyActiveAssignment().isPresent());
        crewCtx.getAmbulanceOperationService().acknowledgeAssignment(a2.getAssignmentId());
        crewCtx.getAmbulanceOperationService().advanceFieldStatus(a2.getAssignmentId(), CaseStatus.EN_ROUTE, "Departed");
        // Public user cannot cancel once EN_ROUTE
        assertThrows(BusinessRuleException.class,
                () -> pubCtx.getEmergencyService().cancelByPublicUser(appCase.getCaseId(), "Too late"));

        crewCtx.getAmbulanceOperationService().reportInabilityToRespond(
                a2.getAssignmentId(), "Traffic blockage + tire puncture", true);

        EmergencyCase afterInability = dispCtx.getEmergencyService().getCaseDetails(appCase.getCaseId());
        assertEquals(CaseStatus.UNDER_REVIEW, afterInability.getCaseStatus());

        // Re-assign back to amb1 and complete full field lifecycle
        AmbulanceAssignment a3 = dispCtx.getDispatchService().assignAmbulance(
                appCase.getCaseId(), amb1.getAmbulanceId(), 3L, "Re-dispatched after abort");
        crewCtx.getAmbulanceOperationService().acknowledgeAssignment(a3.getAssignmentId());
        crewCtx.getAmbulanceOperationService().advanceFieldStatus(a3.getAssignmentId(), CaseStatus.EN_ROUTE, "Rolling");
        crewCtx.getAmbulanceOperationService().advanceFieldStatus(a3.getAssignmentId(), CaseStatus.ARRIVED, "At scene");
        crewCtx.getAmbulanceOperationService().advanceFieldStatus(a3.getAssignmentId(), CaseStatus.PATIENT_PICKED_UP, "Loaded");
        crewCtx.getAmbulanceOperationService().advanceFieldStatus(a3.getAssignmentId(), CaseStatus.HOSPITAL_ARRIVAL, "At NHF");
        dispCtx.getEmergencyService().closeCompletedCase(appCase.getCaseId(), "Handover verified");

        // Fresh AppContext simulates restart persistence check
        AppContext freshCtx = new AppContext(TestDatabaseSupport.testConfig());
        freshCtx.getAuthenticationService().login("inteshar@gmail.com", "bubt1234");
        EmergencyCase persisted = freshCtx.getEmergencyService().getCaseDetails(appCase.getCaseId());
        assertEquals(CaseStatus.COMPLETED, persisted.getCaseStatus());
        List<CaseStatusHistory> hist = freshCtx.getEmergencyService().getCaseHistory(appCase.getCaseId());
        assertTrue(hist.size() >= 8, "Full lifecycle history must persist across fresh context");

        // Cancel remaining phoneCase cleanly
        dispCtx.getEmergencyService().markUnavailable(phoneCase.getCaseId(), "Test cleanup unavailability");
    }

    @Test
    void riskSafetyRulesRedWarningDoesNotBlockAndSuspendedBlocksAppOnly() {
        AppContext pubCtx = new AppContext(TestDatabaseSupport.testConfig());
        String tag = uniqueTag();
        String phone = uniquePhone();
        String email = "risk_" + tag + "@gmail.com";
        User user = pubCtx.getAuthenticationService().registerPublicUser(
                "Risk Citizen " + tag, phone, email, "CitizenPass@123",
                OperationalZone.DHAKA_METRO, "Motijheel", "Near Shapla Chattar", null, null);
        createdUserIds.add(user.getUserId());

        AppContext adminCtx = new AppContext(TestDatabaseSupport.testConfig());
        adminCtx.getAuthenticationService().login("shaharia@gmail.com", "bubt1234");

        // 3 confirmed misuse incidents within 30 days -> escalates to RED warning
        for (int i = 1; i <= 3; i++) {
            adminCtx.getAccountRiskService().recordInvestigationDecision(
                    user.getUserId(), null, null, MisuseDecision.CONFIRMED_MISUSE,
                    "Confirmed prank #" + i, "Verified call log #" + i);
        }

        AccountRisk redRisk = adminCtx.getAccountRiskService().listAllPublicUserRisks().stream()
                .filter(r -> r.getUserId() == user.getUserId()).findFirst().orElseThrow();
        assertEquals(RiskLevel.RED, redRisk.getRiskLevel());
        assertEquals(3, redRisk.getConfirmedMisuseCount());

        // RED account MUST STILL be allowed to submit a genuine emergency request!
        pubCtx.getAuthenticationService().login(email, "CitizenPass@123");
        EmergencyCase genuineCase = pubCtx.getEmergencyService().createAppRequest(new AppRequestCommand(
                "Risk Citizen " + tag, phone, "Mother " + tag, 68, true,
                EmergencyCategory.STROKE_NEURO, "Genuine stroke warning while RED", 5,
                OperationalZone.DHAKA_METRO, "Motijheel " + tag, "Near Bank Gate"));
        createdCaseIds.add(genuineCase.getCaseId());
        assertEquals(CaseStatus.SUBMITTED, genuineCase.getCaseStatus());

        // Admin suspends app privileges -> app submission rejected, phone hotline still succeeds!
        adminCtx.getAccountRiskService().recordInvestigationDecision(
                user.getUserId(), genuineCase.getCaseId(), null, MisuseDecision.SUSPEND_APP,
                "App privilege restriction", "Restricted app channel after repeated misuse");

        assertThrows(BusinessRuleException.class, () -> pubCtx.getEmergencyService().createAppRequest(
                new AppRequestCommand("Risk Citizen " + tag, phone, "Self", 30, false,
                        EmergencyCategory.GENERAL_MEDICAL, "Blocked app attempt", 3,
                        OperationalZone.DHAKA_METRO, "New Street " + tag, "Landmark")));

        AppContext opCtx = new AppContext(TestDatabaseSupport.testConfig());
        opCtx.getAuthenticationService().login("biplob@gmail.com", "bubt1234");
        assertFalse(opCtx.getTelephoneRegistrationService().findPotentialDuplicates(phone).isEmpty());
        EmergencyCase phoneFallback = opCtx.getTelephoneRegistrationService().registerTelephoneCase(
                new PhoneCaseCommand("Risk Citizen " + tag, phone, "Risk Citizen " + tag, 30, false,
                        EmergencyCategory.CARDIAC, "Hotline call while app suspended", 4,
                        OperationalZone.DHAKA_METRO, "Motijheel " + tag, "Landmark",
                        false, null, true));
        createdCaseIds.add(phoneFallback.getCaseId());
        assertEquals(SourceType.PHONE, phoneFallback.getSourceType());

        // Admin reactivates app privileges
        adminCtx.getAccountRiskService().reactivateAppPrivileges(user.getUserId(), "User verified and cleared");
        AccountRisk reactivated = adminCtx.getAccountRiskService().listAllPublicUserRisks().stream()
                .filter(r -> r.getUserId() == user.getUserId()).findFirst().orElseThrow();
        assertFalse(reactivated.getRiskLevel() == RiskLevel.SUSPENDED);
        assertNotNull(adminCtx.getReportService().getOperationalSummary());
    }
}
