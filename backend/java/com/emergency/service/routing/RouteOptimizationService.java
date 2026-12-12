package com.emergency.service.routing;

import com.emergency.config.TransactionManager;
import com.emergency.dao.dispatch.AmbulanceDao;
import com.emergency.dao.dispatch.HospitalDao;
import com.emergency.dao.intake.EmergencyCaseDao;
import com.emergency.dao.routing.DispatchRouteDao;
import com.emergency.dao.routing.RoadNetworkDao;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.DispatchRoute;
import com.emergency.model.entity.DispatchRouteStep;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.Hospital;
import com.emergency.model.entity.RoadEdge;
import com.emergency.model.entity.RoadNode;
import com.emergency.model.entity.User;
import com.emergency.model.enums.RoadNodeType;
import com.emergency.model.enums.RoleType;
import com.emergency.model.enums.RouteLegType;
import com.emergency.model.enums.TrafficStatus;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import com.emergency.service.dispatch.DispatchService;
import com.emergency.service.governance.AuditService;
import com.emergency.validation.InputValidator;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Coordinates Dhaka road network lookups and Dijkstra shortest-path ambulance routing.
 */
public class RouteOptimizationService {

    private final TransactionManager txManager;
    private final RoadNetworkDao roadNetworkDao;
    private final DispatchRouteDao dispatchRouteDao;
    private final AmbulanceDao ambulanceDao;
    private final EmergencyCaseDao caseDao;
    private final HospitalDao hospitalDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public record RoutePlan(
            DispatchRoute route,
            List<DispatchRouteStep> steps,
            double toSceneDistanceKm,
            double toSceneMinutes,
            double toHospitalDistanceKm,
            double toHospitalMinutes
    ) {
        public String formatStepPath() {
            return route.formatPathSummary();
        }
    }

    public record AmbulanceRecommendation(
            Ambulance ambulance,
            Hospital recommendedHospital,
            RoutePlan plan
    ) {
    }

    public RouteOptimizationService(
            TransactionManager txManager,
            RoadNetworkDao roadNetworkDao,
            DispatchRouteDao dispatchRouteDao,
            AmbulanceDao ambulanceDao,
            EmergencyCaseDao caseDao,
            HospitalDao hospitalDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.roadNetworkDao = roadNetworkDao;
        this.dispatchRouteDao = dispatchRouteDao;
        this.ambulanceDao = ambulanceDao;
        this.caseDao = caseDao;
        this.hospitalDao = hospitalDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public List<RoadNode> listNodes() {
        AuthorizationGuard.requireAuthenticated(sessionContext);
        return txManager.inReadOnly(roadNetworkDao::findAllNodes);
    }

    public List<RoadEdge> listEdges() {
        AuthorizationGuard.requireAuthenticated(sessionContext);
        return txManager.inReadOnly(roadNetworkDao::findAllEdges);
    }

    public Optional<DispatchRoute> getPersistedRouteForAssignment(long assignmentId) {
        AuthorizationGuard.requireRole(sessionContext,
                RoleType.DISPATCHER, RoleType.AMBULANCE_PERSONNEL, RoleType.ADMIN);
        return txManager.inReadOnly(conn -> dispatchRouteDao.findByAssignmentId(conn, assignmentId));
    }

    public RoutePlan planRoutePreview(long caseId, long ambulanceId, Long destinationHospitalId) {
        AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER, RoleType.ADMIN);
        return txManager.inReadOnly(conn -> {
            EmergencyCase ec = caseDao.findById(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            Ambulance amb = ambulanceDao.findById(conn, ambulanceId)
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));
            Hospital hosp = destinationHospitalId == null ? null : hospitalDao.findById(conn, destinationHospitalId)
                    .orElseThrow(() -> new NotFoundException("Destination hospital not found."));
            return computeRoutePlanInConnection(conn, ec, amb, hosp)
                    .orElseThrow(() -> new BusinessRuleException(
                            "No passable road path exists for the selected ambulance/scene/hospital."));
        });
    }

    public List<AmbulanceRecommendation> recommendNearestAmbulances(long caseId, Long preferredHospitalId) {
        AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER, RoleType.ADMIN);
        return txManager.inReadOnly(conn -> {
            EmergencyCase ec = caseDao.findById(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            List<Ambulance> available = ambulanceDao.findAvailable(conn);
            if (available.isEmpty()) {
                return List.of();
            }
            List<Hospital> activeHospitals = hospitalDao.findAll(conn, true);
            Hospital fixedHospital = null;
            if (preferredHospitalId != null) {
                fixedHospital = activeHospitals.stream()
                        .filter(h -> h.getHospitalId() == preferredHospitalId)
                        .findFirst()
                        .orElseThrow(() -> new NotFoundException("Selected hospital not found."));
            }

            List<RoadNode> allNodes = roadNetworkDao.findAllNodes(conn);
            if (allNodes.isEmpty()) {
                return List.of();
            }
            List<RoadEdge> allEdges = roadNetworkDao.findAllEdges(conn);
            Map<Long, RoadNode> nodesById = indexNodes(allNodes);
            Map<Long, List<RoadEdge>> adjacency = DijkstraRouter.buildAdjacency(allEdges);

            RoadNode sceneNode = resolveCaseSceneNode(ec, allNodes, nodesById);
            if (sceneNode == null) {
                return List.of();
            }

            Hospital bestHospital = fixedHospital != null
                    ? fixedHospital
                    : selectNearestHospital(sceneNode, activeHospitals, allNodes, nodesById, adjacency);

            RoadNode hospitalNode = bestHospital != null
                    ? resolveHospitalGateNode(bestHospital, allNodes)
                    : null;

            List<AmbulanceRecommendation> ranked = new ArrayList<>();
            for (Ambulance amb : available) {
                RoadNode originNode = resolveAmbulanceOriginNode(amb, allNodes, nodesById);
                if (originNode == null) {
                    continue;
                }
                Optional<RoutePlan> plan = buildRoutePlan(originNode, sceneNode, hospitalNode, nodesById, adjacency);
                if (plan.isPresent()) {
                    ranked.add(new AmbulanceRecommendation(amb, bestHospital, plan.get()));
                }
            }

            ranked.sort(Comparator
                    .comparingDouble((AmbulanceRecommendation r) -> r.plan().toSceneMinutes())
                    .thenComparingDouble(r -> r.plan().route().getEstimatedMinutes())
                    .thenComparingDouble(r -> r.plan().route().getTotalDistanceKm())
                    .thenComparing(r -> r.ambulance().getRegistrationNumber()));
            return ranked;
        });
    }

    public void updateTrafficStatus(long fromNodeId, long toNodeId, TrafficStatus status) {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER, RoleType.ADMIN);
        InputValidator.requireNonNull(status, "Traffic status");
        txManager.inTransactionVoid(conn -> {
            roadNetworkDao.updateTrafficStatus(conn, fromNodeId, toNodeId, status);
            auditService.record(conn, actor.getUserId(), "UPDATE_TRAFFIC", "ROAD_EDGE", fromNodeId,
                    null, status.name(), "Updated road segment " + fromNodeId + "->" + toNodeId + " to " + status.name());
        });
    }

    /**
     * Package-usable helper invoked inside DispatchService ACID transactions.
     */
    public Optional<RoutePlan> computeRoutePlanInConnection(
            Connection conn, EmergencyCase ec, Ambulance amb, Hospital hospital) throws SQLException {
        List<RoadNode> allNodes = roadNetworkDao.findAllNodes(conn);
        if (allNodes.isEmpty()) {
            return Optional.empty();
        }
        List<RoadEdge> allEdges = roadNetworkDao.findAllEdges(conn);
        Map<Long, RoadNode> nodesById = indexNodes(allNodes);
        Map<Long, List<RoadEdge>> adjacency = DijkstraRouter.buildAdjacency(allEdges);

        RoadNode originNode = resolveAmbulanceOriginNode(amb, allNodes, nodesById);
        RoadNode sceneNode = resolveCaseSceneNode(ec, allNodes, nodesById);
        RoadNode hospitalNode = hospital != null ? resolveHospitalGateNode(hospital, allNodes) : null;

        if (originNode == null || sceneNode == null) {
            return Optional.empty();
        }
        return buildRoutePlan(originNode, sceneNode, hospitalNode, nodesById, adjacency);
    }

    private Optional<RoutePlan> buildRoutePlan(
            RoadNode originNode,
            RoadNode sceneNode,
            RoadNode hospitalNode,
            Map<Long, RoadNode> nodesById,
            Map<Long, List<RoadEdge>> adjacency) {
        Optional<DijkstraRouter.ShortestPathResult> toSceneOpt = DijkstraRouter.findShortestPath(
                nodesById, adjacency, originNode.getNodeId(), sceneNode.getNodeId());
        if (toSceneOpt.isEmpty()) {
            return Optional.empty();
        }
        DijkstraRouter.ShortestPathResult toScene = toSceneOpt.get();

        DijkstraRouter.ShortestPathResult toHospital = null;
        if (hospitalNode != null) {
            Optional<DijkstraRouter.ShortestPathResult> toHospitalOpt = DijkstraRouter.findShortestPath(
                    nodesById, adjacency, sceneNode.getNodeId(), hospitalNode.getNodeId());
            if (toHospitalOpt.isEmpty()) {
                return Optional.empty();
            }
            toHospital = toHospitalOpt.get();
        }

        DispatchRoute route = new DispatchRoute();
        route.setOriginNodeId(originNode.getNodeId());
        route.setOriginNodeName(originNode.getNodeName());
        route.setSceneNodeId(sceneNode.getNodeId());
        route.setSceneNodeName(sceneNode.getNodeName());
        if (hospitalNode != null) {
            route.setHospitalNodeId(hospitalNode.getNodeId());
            route.setHospitalNodeName(hospitalNode.getNodeName());
        }

        double totalKm = toScene.totalDistanceKm() + (toHospital != null ? toHospital.totalDistanceKm() : 0.0);
        double totalMin = toScene.estimatedMinutes() + (toHospital != null ? toHospital.estimatedMinutes() : 0.0);
        route.setTotalDistanceKm(totalKm);
        route.setEstimatedMinutes(totalMin);

        List<DispatchRouteStep> steps = buildNormalizedSteps(toScene, toHospital);
        route.setSteps(steps);

        return Optional.of(new RoutePlan(
                route,
                steps,
                toScene.totalDistanceKm(),
                toScene.estimatedMinutes(),
                toHospital != null ? toHospital.totalDistanceKm() : 0.0,
                toHospital != null ? toHospital.estimatedMinutes() : 0.0
        ));
    }

    private List<DispatchRouteStep> buildNormalizedSteps(
            DijkstraRouter.ShortestPathResult toScene,
            DijkstraRouter.ShortestPathResult toHospital) {
        List<DispatchRouteStep> steps = new ArrayList<>();
        int stepOrder = 1;
        double cumKm = 0.0;
        double cumMin = 0.0;

        List<RoadNode> leg1Nodes = toScene.nodes();
        List<RoadEdge> leg1Edges = toScene.edges();
        for (int i = 0; i < leg1Nodes.size(); i++) {
            if (i > 0) {
                RoadEdge e = leg1Edges.get(i - 1);
                cumKm += e.getDistanceKm();
                cumMin += e.effectiveTravelMinutes();
            }
            steps.add(makeStep(stepOrder++, RouteLegType.TO_SCENE, leg1Nodes.get(i), cumKm, cumMin));
        }

        if (toHospital != null) {
            List<RoadNode> leg2Nodes = toHospital.nodes();
            List<RoadEdge> leg2Edges = toHospital.edges();
            for (int i = 1; i < leg2Nodes.size(); i++) {
                RoadEdge e = leg2Edges.get(i - 1);
                cumKm += e.getDistanceKm();
                cumMin += e.effectiveTravelMinutes();
                steps.add(makeStep(stepOrder++, RouteLegType.TO_HOSPITAL, leg2Nodes.get(i), cumKm, cumMin));
            }
        }
        return steps;
    }

    private DispatchRouteStep makeStep(
            int stepOrder, RouteLegType legType, RoadNode node, double cumKm, double cumMin) {
        DispatchRouteStep step = new DispatchRouteStep();
        step.setStepOrder(stepOrder);
        step.setLegType(legType);
        step.setNodeId(node.getNodeId());
        step.setNodeCode(node.getNodeCode());
        step.setNodeName(node.getNodeName());
        step.setCumulativeDistanceKm(cumKm);
        step.setCumulativeMinutes(cumMin);
        return step;
    }

    private Hospital selectNearestHospital(
            RoadNode sceneNode,
            List<Hospital> activeHospitals,
            List<RoadNode> allNodes,
            Map<Long, RoadNode> nodesById,
            Map<Long, List<RoadEdge>> adjacency) {
        Hospital best = null;
        double bestMin = Double.POSITIVE_INFINITY;
        for (Hospital h : activeHospitals) {
            RoadNode gate = resolveHospitalGateNode(h, allNodes);
            if (gate == null) {
                continue;
            }
            Optional<DijkstraRouter.ShortestPathResult> path = DijkstraRouter.findShortestPath(
                    nodesById, adjacency, sceneNode.getNodeId(), gate.getNodeId());
            if (path.isPresent() && path.get().estimatedMinutes() < bestMin) {
                bestMin = path.get().estimatedMinutes();
                best = h;
            }
        }
        return best;
    }

    private RoadNode resolveAmbulanceOriginNode(
            Ambulance amb, List<RoadNode> allNodes, Map<Long, RoadNode> nodesById) {
        if (amb.getBaseNodeId() != null && nodesById.containsKey(amb.getBaseNodeId())) {
            return nodesById.get(amb.getBaseNodeId());
        }
        return findZoneHub(allNodes, amb.getOperationalZone());
    }

    private RoadNode resolveCaseSceneNode(
            EmergencyCase ec, List<RoadNode> allNodes, Map<Long, RoadNode> nodesById) {
        if (ec.getNearestNodeId() != null && nodesById.containsKey(ec.getNearestNodeId())) {
            return nodesById.get(ec.getNearestNodeId());
        }
        String text = ((ec.getLocation() != null ? ec.getLocation() : "")
                + " " + (ec.getLandmark() != null ? ec.getLandmark() : "")).toLowerCase(Locale.ROOT);
        for (RoadNode node : allNodes) {
            for (String token : node.getNodeName().toLowerCase(Locale.ROOT).split("[/\\s,-]+")) {
                if (token.length() >= 4 && text.contains(token)) {
                    return node;
                }
            }
        }
        return findZoneHub(allNodes, ec.getOperationalZone());
    }

    private RoadNode resolveHospitalGateNode(Hospital hospital, List<RoadNode> allNodes) {
        for (RoadNode node : allNodes) {
            if (node.getHospitalId() != null && node.getHospitalId().longValue() == hospital.getHospitalId()) {
                return node;
            }
        }
        return findZoneHub(allNodes, hospital.getOperationalZone());
    }

    private RoadNode findZoneHub(List<RoadNode> allNodes, com.emergency.model.enums.OperationalZone zone) {
        for (RoadNode node : allNodes) {
            if (node.getOperationalZone() == zone && node.getNodeType() == RoadNodeType.ZONE_HUB) {
                return node;
            }
        }
        for (RoadNode node : allNodes) {
            if (node.getOperationalZone() == zone) {
                return node;
            }
        }
        return allNodes.isEmpty() ? null : allNodes.get(0);
    }

    private Map<Long, RoadNode> indexNodes(List<RoadNode> nodes) {
        Map<Long, RoadNode> map = new LinkedHashMap<>();
        for (RoadNode n : nodes) {
            map.put(n.getNodeId(), n);
        }
        return map;
    }
}
