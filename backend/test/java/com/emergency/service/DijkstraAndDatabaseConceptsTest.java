package com.emergency.service;

import com.emergency.config.AppContext;
import com.emergency.dao.routing.DispatchRouteDao;
import com.emergency.dao.routing.RoadNetworkDao;
import com.emergency.exception.DataAccessException;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.AmbulanceAssignment;
import com.emergency.model.entity.DispatchRoute;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.RoadEdge;
import com.emergency.model.entity.RoadNode;
import com.emergency.model.enums.AmbulanceType;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RoadNodeType;
import com.emergency.model.enums.SourceType;
import com.emergency.model.enums.TrafficStatus;
import com.emergency.service.intake.EmergencyPriorityComparator;
import com.emergency.service.routing.DijkstraRouter;
import com.emergency.service.routing.RouteOptimizationService;
import com.emergency.service.intake.TelephoneRegistrationService.PhoneCaseCommand;
import com.emergency.support.TestDatabaseSupport;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.function.Function;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies Dijkstra shortest-path routing, Priority + FIFO scheduling, ACID COMMIT/ROLLBACK,
 * CHECK constraints, and CASCADE/RESTRICT/SET NULL referential actions against real InnoDB.
 */
class DijkstraAndDatabaseConceptsTest {

    @Test
    void priorityBasedSchedulingUsesSeverityDescThenFifoArrivalOrder() {
        Instant t1 = Instant.parse("2026-12-12T01:00:00Z");
        Instant t2 = Instant.parse("2026-12-12T01:02:00Z");
        Instant t3 = Instant.parse("2026-12-12T01:01:00Z");

        EmergencyCase lowEarly = makeCase(1L, 2, t1);
        EmergencyCase highLate = makeCase(2L, 5, t2);
        EmergencyCase highEarly = makeCase(3L, 5, t1);
        EmergencyCase midTieSecondId = makeCase(11L, 3, t3);
        EmergencyCase midTieFirstId = makeCase(10L, 3, t3);

        List<EmergencyCase> ordered = EmergencyPriorityComparator.orderWithPriorityQueue(
                List.of(lowEarly, highLate, midTieSecondId, highEarly, midTieFirstId));

        assertEquals(List.of(3L, 2L, 10L, 11L, 1L),
                ordered.stream().map(EmergencyCase::getCaseId).toList());
    }

    @Test
    void dijkstraAvoidsCongestedAndBlockedRoadsAndRecommendsNearestAmbulance() {
        AppContext ctx = new AppContext(TestDatabaseSupport.testConfig());
        ctx.getAuthenticationService().login("inteshar@gmail.com", "bubt1234");

        // Verify pure Dijkstra graph route from DM-HUB (1) to DM-SHAHBAGH (2):
        // Direct link 1->2 is MODERATE (10.5 * 1.35 = 14.175 min),
        // whereas 1 -> 5 (Kalabagan) -> 2 (Shahbagh) is CLEAR (4.0 + 6.0 = 10.0 min, 4.1 km).
        List<RoadNode> nodes = ctx.getRouteOptimizationService().listNodes();
        List<RoadEdge> edges = ctx.getRouteOptimizationService().listEdges();
        Map<Long, RoadNode> byId = nodes.stream().collect(Collectors.toMap(RoadNode::getNodeId, Function.identity()));
        Map<Long, List<RoadEdge>> adj = DijkstraRouter.buildAdjacency(edges);

        Optional<DijkstraRouter.ShortestPathResult> fastest = DijkstraRouter.findShortestPath(byId, adj, 1L, 2L);
        assertTrue(fastest.isPresent());
        assertEquals(List.of(1L, 5L, 2L), fastest.get().nodes().stream().map(RoadNode::getNodeId).toList());
        assertEquals(4.10, fastest.get().totalDistanceKm(), 0.01);
        assertEquals(10.00, fastest.get().estimatedMinutes(), 0.01);

        // If 5 -> 2 (Elephant Road) becomes BLOCKED, Dijkstra dynamically routes around it via 5 -> 3 -> 2
        ctx.getRouteOptimizationService().updateTrafficStatus(5L, 2L, TrafficStatus.BLOCKED);
        try {
            List<RoadEdge> updatedEdges = ctx.getRouteOptimizationService().listEdges();
            Optional<DijkstraRouter.ShortestPathResult> rerouted = DijkstraRouter.findShortestPath(
                    byId, DijkstraRouter.buildAdjacency(updatedEdges), 1L, 2L);
            assertTrue(rerouted.isPresent());
            assertEquals(List.of(1L, 5L, 3L, 2L),
                    rerouted.get().nodes().stream().map(RoadNode::getNodeId).toList());
            assertFalse(rerouted.get().edges().stream().anyMatch(e -> e.getTrafficStatus() == TrafficStatus.BLOCKED));
        } finally {
            ctx.getRouteOptimizationService().updateTrafficStatus(5L, 2L, TrafficStatus.CLEAR);
        }

        // Verify Savar case recommendation ranks Savar unit SV-AMB-04 fastest
        List<RouteOptimizationService.AmbulanceRecommendation> savarRecs =
                ctx.getRouteOptimizationService().recommendNearestAmbulances(2L, null);
        assertFalse(savarRecs.isEmpty());
        assertEquals("SV-AMB-04", savarRecs.get(0).ambulance().getRegistrationNumber());
    }

    @Test
    void dispatchPersistsNormalizedRouteAtomicallyAndRollbackPreservesConsistency() {
        AppContext adminCtx = new AppContext(TestDatabaseSupport.testConfig());
        adminCtx.getAuthenticationService().login("shaharia@gmail.com", "bubt1234");
        String tag = UUID.randomUUID().toString().substring(0, 8);
        Ambulance tempAmb = adminCtx.getAmbulanceService().createAmbulance(
                "RT-" + tag, AmbulanceType.BASIC_LIFE_SUPPORT, OperationalZone.DHAKA_METRO, null, "Route test unit");

        AppContext opCtx = new AppContext(TestDatabaseSupport.testConfig());
        opCtx.getAuthenticationService().login("biplob@gmail.com", "bubt1234");
        EmergencyCase ec = opCtx.getTelephoneRegistrationService().registerTelephoneCase(
                new PhoneCaseCommand("Caller " + tag, "017" + String.format("%08d", Math.abs(tag.hashCode() % 100000000)),
                        "Patient " + tag, 50, true, EmergencyCategory.CARDIAC, "Chest tightness", 5,
                        OperationalZone.DHAKA_METRO, "Kalabagan Road " + tag, "Green Road", false, null, true, 1L));

        AppContext dispCtx = new AppContext(TestDatabaseSupport.testConfig());
        dispCtx.getAuthenticationService().login("inteshar@gmail.com", "bubt1234");
        AmbulanceAssignment assignment = dispCtx.getDispatchService().assignAmbulance(
                ec.getCaseId(), tempAmb.getAmbulanceId(), 1L, "Route persistence check");

        Optional<DispatchRoute> savedRoute = dispCtx.getRouteOptimizationService()
                .getPersistedRouteForAssignment(assignment.getAssignmentId());
        assertTrue(savedRoute.isPresent(), "Dijkstra route must commit inside the dispatch transaction");
        assertTrue(savedRoute.get().getSteps().size() >= 3);
        assertEquals(2L, savedRoute.get().getHospitalNodeId());

        // Cleanup synthetic test case/assignment cleanly while proving ACID rollback on CHECK error
        assertThrows(DataAccessException.class, () -> dispCtx.getTransactionManager().inTransactionVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE emergency_cases SET location = ? WHERE case_id = ?")) {
                ps.setString(1, "TEMP_BEFORE_ROLLBACK");
                ps.setLong(2, ec.getCaseId());
                ps.executeUpdate();
            }
            // Violate CHECK (severity_level BETWEEN 1 AND 5) -> entire transaction must ROLLBACK
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE emergency_cases SET severity_level = ? WHERE case_id = ?")) {
                ps.setInt(1, 99);
                ps.setLong(2, ec.getCaseId());
                ps.executeUpdate();
            }
        }));

        EmergencyCase afterRollback = dispCtx.getEmergencyService().getCaseDetails(ec.getCaseId());
        assertEquals("Kalabagan Road " + tag, afterRollback.getLocation(),
                "ROLLBACK must undo earlier statement in the failed transaction");

        // Remove synthetic test entities cleanly
        dispCtx.getTransactionManager().inTransactionVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM ambulance_assignments WHERE assignment_id = ?")) {
                ps.setLong(1, assignment.getAssignmentId());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM emergency_cases WHERE case_id = ?")) {
                ps.setLong(1, ec.getCaseId());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM ambulances WHERE ambulance_id = ?")) {
                ps.setLong(1, tempAmb.getAmbulanceId());
                ps.executeUpdate();
            }
        });
    }

    @Test
    void enforcesInnoDbEngineForeignKeysCascadeRestrictAndSetNull() {
        AppContext ctx = new AppContext(TestDatabaseSupport.testConfig());
        String tag = UUID.randomUUID().toString().substring(0, 6);

        ctx.getTransactionManager().inTransactionVoid(conn -> {
            // Verify InnoDB storage engine on routing & core tables
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT ENGINE FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name IN ('emergency_cases','road_nodes','road_edges','dispatch_routes','dispatch_route_steps')");
                 ResultSet rs = ps.executeQuery()) {
                int count = 0;
                while (rs.next()) {
                    assertEquals("InnoDB", rs.getString(1));
                    count++;
                }
                assertEquals(5, count);
            }

            // Create two temporary road nodes + an edge + a temporary ambulance pointing to node A
            long nodeA = insertTempNode(conn, "TMP-A-" + tag, "Temp Node A");
            long nodeB = insertTempNode(conn, "TMP-B-" + tag, "Temp Node B");

            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO road_edges (from_node_id, to_node_id, road_name, distance_km, travel_time_minutes, traffic_status) VALUES (?, ?, ?, 1.50, 4.00, 'CLEAR')")) {
                ps.setLong(1, nodeA);
                ps.setLong(2, nodeB);
                ps.setString(3, "Temp Test Link");
                ps.executeUpdate();
            }

            long ambId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO ambulances (registration_number, ambulance_type, operational_zone, operational_status, base_node_id, active_status) VALUES (?, 'BASIC_LIFE_SUPPORT', 'DHAKA_METRO', 'AVAILABLE', ?, TRUE)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, "FK-" + tag);
                ps.setLong(2, nodeA);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    assertTrue(keys.next());
                    ambId = keys.getLong(1);
                }
            }

            // Deleting nodeA triggers ON DELETE CASCADE on road_edges AND ON DELETE SET NULL on ambulances.base_node_id
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM road_nodes WHERE node_id = ?")) {
                ps.setLong(1, nodeA);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM road_edges WHERE from_node_id = ?")) {
                ps.setLong(1, nodeA);
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals(0, rs.getInt(1), "ON DELETE CASCADE must remove connected road edges");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT base_node_id FROM ambulances WHERE ambulance_id = ?")) {
                ps.setLong(1, ambId);
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals(null, rs.getObject(1), "ON DELETE SET NULL must preserve ambulance row");
                }
            }

            // Deleting seeded node 1 referenced by historical dispatch_routes must fail via ON DELETE RESTRICT
            assertThrows(SQLException.class, () -> {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM road_nodes WHERE node_id = 1")) {
                    ps.executeUpdate();
                }
            });

            // Clean temporary rows
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM ambulances WHERE ambulance_id = ?")) {
                ps.setLong(1, ambId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM road_nodes WHERE node_id = ?")) {
                ps.setLong(1, nodeB);
                ps.executeUpdate();
            }
        });
    }

    private static long insertTempNode(java.sql.Connection conn, String code, String name) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO road_nodes (node_code, node_name, operational_zone, node_type, hospital_id) VALUES (?, ?, 'DHAKA_METRO', 'INTERSECTION', NULL)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                assertTrue(keys.next());
                return keys.getLong(1);
            }
        }
    }

    private static EmergencyCase makeCase(long id, int severity, Instant createdAt) {
        EmergencyCase ec = new EmergencyCase();
        ec.setCaseId(id);
        ec.setSeverityLevel(severity);
        ec.setCreatedAt(createdAt);
        ec.setSourceType(SourceType.APP);
        return ec;
    }
}
