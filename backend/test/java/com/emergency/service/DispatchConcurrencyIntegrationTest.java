package com.emergency.service;

import com.emergency.config.AppContext;
import com.emergency.exception.ConcurrencyConflictException;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.AmbulanceAssignment;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.enums.AmbulanceType;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import com.emergency.service.intake.TelephoneRegistrationService.PhoneCaseCommand;
import com.emergency.support.TestDatabaseSupport;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Acceptance test verifying that concurrent dispatchers racing for the same ambulance
 * cannot double-book it: exactly one succeeds, the other receives a clear failure,
 * zero partial changes persist, and the losing case remains assignable.
 */
class DispatchConcurrencyIntegrationTest {

    private final List<Long> createdCaseIds = new ArrayList<>();
    private final List<Long> createdAmbulanceIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        AppContext cleanupCtx = new AppContext(TestDatabaseSupport.testConfig());
        cleanupCtx.getTransactionManager().inTransactionVoid(conn -> {
            for (Long caseId : createdCaseIds) {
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
        });
    }

    @Test
    void preventsDoubleAssignmentUnderConcurrentDispatchers() throws Exception {
        for (int round = 0; round < 3; round++) {
            runSingleRaceRound(round);
        }
    }

    private void runSingleRaceRound(int round) throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 8);

        AppContext adminCtx = new AppContext(TestDatabaseSupport.testConfig());
        adminCtx.getAuthenticationService().login("shaharia@gmail.com", "bubt1234");
        Ambulance contestedAmbulance = adminCtx.getAmbulanceService().createAmbulance(
                "RACE-" + round + "-" + tag, AmbulanceType.ADVANCED_LIFE_SUPPORT,
                OperationalZone.DHAKA_METRO, null, "Concurrency test ambulance");
        Ambulance backupAmbulance = adminCtx.getAmbulanceService().createAmbulance(
                "BKUP-" + round + "-" + tag, AmbulanceType.BASIC_LIFE_SUPPORT,
                OperationalZone.DHAKA_METRO, null, "Backup unit");
        createdAmbulanceIds.add(contestedAmbulance.getAmbulanceId());
        createdAmbulanceIds.add(backupAmbulance.getAmbulanceId());

        AppContext opCtx = new AppContext(TestDatabaseSupport.testConfig());
        opCtx.getAuthenticationService().login("biplob@gmail.com", "bubt1234");

        EmergencyCase caseA = opCtx.getTelephoneRegistrationService().registerTelephoneCase(
                new PhoneCaseCommand("Caller A " + tag, "017" + String.format("%08d", (1000 + round)),
                        "Patient A", 40, true, EmergencyCategory.CARDIAC, "Race Case A", 5,
                        OperationalZone.DHAKA_METRO, "Location A " + tag, "Landmark A", false, null, true, 1L));
        EmergencyCase caseB = opCtx.getTelephoneRegistrationService().registerTelephoneCase(
                new PhoneCaseCommand("Caller B " + tag, "018" + String.format("%08d", (2000 + round)),
                        "Patient B", 42, true, EmergencyCategory.TRAUMA_ACCIDENT, "Race Case B", 5,
                        OperationalZone.DHAKA_METRO, "Location B " + tag, "Landmark B", false, null, true, 1L));
        createdCaseIds.add(caseA.getCaseId());
        createdCaseIds.add(caseB.getCaseId());

        AppContext disp1Ctx = new AppContext(TestDatabaseSupport.testConfig());
        disp1Ctx.getAuthenticationService().login("inteshar@gmail.com", "bubt1234");
        disp1Ctx.getEmergencyService().beginReview(caseA.getCaseId());

        AppContext disp2Ctx = new AppContext(TestDatabaseSupport.testConfig());
        disp2Ctx.getAuthenticationService().login("dispatcher2@gmail.com", "bubt1234");
        disp2Ctx.getEmergencyService().beginReview(caseB.getCaseId());

        CyclicBarrier startGate = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Result> task1 = () -> attemptDispatch(startGate, disp1Ctx, caseA.getCaseId(), contestedAmbulance.getAmbulanceId());
            Callable<Result> task2 = () -> attemptDispatch(startGate, disp2Ctx, caseB.getCaseId(), contestedAmbulance.getAmbulanceId());

            Future<Result> f1 = pool.submit(task1);
            Future<Result> f2 = pool.submit(task2);
            Result r1 = f1.get();
            Result r2 = f2.get();

            int successes = (r1.assignment != null ? 1 : 0) + (r2.assignment != null ? 1 : 0);
            int failures = (r1.failure != null ? 1 : 0) + (r2.failure != null ? 1 : 0);
            assertEquals(1, successes, "Exactly one concurrent dispatcher must succeed in round " + round);
            assertEquals(1, failures, "Exactly one concurrent dispatcher must fail in round " + round);

            Throwable failure = r1.failure != null ? r1.failure : r2.failure;
            assertTrue(failure instanceof ConcurrencyConflictException,
                    "Expected ConcurrencyConflictException, got: " + failure);

            long winningCaseId = r1.assignment != null ? caseA.getCaseId() : caseB.getCaseId();
            long losingCaseId = r1.assignment != null ? caseB.getCaseId() : caseA.getCaseId();

            EmergencyCase winnerState = disp1Ctx.getEmergencyService().getCaseDetails(winningCaseId);
            EmergencyCase loserState = disp2Ctx.getEmergencyService().getCaseDetails(losingCaseId);
            assertEquals(CaseStatus.AMBULANCE_ASSIGNED, winnerState.getCaseStatus());
            assertEquals(CaseStatus.UNDER_REVIEW, loserState.getCaseStatus());

            // Verify at DB level that contested ambulance has strictly 1 active row
            Integer activeRows = disp1Ctx.getTransactionManager().inReadOnly(conn -> {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM ambulance_assignments WHERE ambulance_id = ? AND released_at IS NULL")) {
                    ps.setLong(1, contestedAmbulance.getAmbulanceId());
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        return rs.getInt(1);
                    }
                }
            });
            assertEquals(1, activeRows);

            // Losing case remains completely clean and eligible for another ambulance
            AmbulanceAssignment recovery = disp2Ctx.getDispatchService().assignAmbulance(
                    losingCaseId, backupAmbulance.getAmbulanceId(), 1L, "Dispatched backup ambulance");
            assertNotNull(recovery);
            assertEquals(CaseStatus.AMBULANCE_ASSIGNED,
                    disp2Ctx.getEmergencyService().getCaseDetails(losingCaseId).getCaseStatus());
        } finally {
            pool.shutdownNow();
        }
    }

    private Result attemptDispatch(CyclicBarrier gate, AppContext ctx, long caseId, long ambulanceId) {
        try {
            gate.await();
            AmbulanceAssignment a = ctx.getDispatchService().assignAmbulance(caseId, ambulanceId, 1L, "Concurrent dispatch");
            return new Result(a, null);
        } catch (Throwable ex) {
            return new Result(null, ex);
        }
    }

    private record Result(AmbulanceAssignment assignment, Throwable failure) {}
}
