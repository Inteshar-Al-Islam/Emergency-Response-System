package com.emergency.dao.routing;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.DispatchRoute;
import com.emergency.model.entity.DispatchRouteStep;
import com.emergency.model.enums.RouteLegType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC persistence for computed Dijkstra shortest-path routes and normalized 3NF step records.
 */
public class DispatchRouteDao {

    private static final String ROUTE_SELECT = """
            SELECT dr.route_id, dr.assignment_id,
                   dr.origin_node_id, onode.node_name AS origin_node_name,
                   dr.scene_node_id, snode.node_name AS scene_node_name,
                   dr.hospital_node_id, hnode.node_name AS hospital_node_name,
                   dr.total_distance_km, dr.estimated_minutes, dr.computed_at
            FROM dispatch_routes dr
            JOIN road_nodes onode ON onode.node_id = dr.origin_node_id
            JOIN road_nodes snode ON snode.node_id = dr.scene_node_id
            LEFT JOIN road_nodes hnode ON hnode.node_id = dr.hospital_node_id
            """;

    public long insertRouteWithSteps(Connection conn, DispatchRoute route, List<DispatchRouteStep> steps)
            throws SQLException {
        String insertRouteSql = """
                INSERT INTO dispatch_routes (
                    assignment_id, origin_node_id, scene_node_id, hospital_node_id,
                    total_distance_km, estimated_minutes
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;
        long routeId;
        try (PreparedStatement ps = conn.prepareStatement(insertRouteSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, route.getAssignmentId());
            ps.setLong(2, route.getOriginNodeId());
            ps.setLong(3, route.getSceneNodeId());
            DaoHelper.setNullableLong(ps, 4, route.getHospitalNodeId());
            ps.setBigDecimal(5, BigDecimal.valueOf(route.getTotalDistanceKm()).setScale(2, RoundingMode.HALF_UP));
            ps.setBigDecimal(6, BigDecimal.valueOf(route.getEstimatedMinutes()).setScale(2, RoundingMode.HALF_UP));
            ps.executeUpdate();
            routeId = DaoHelper.extractGeneratedId(ps);
            route.setRouteId(routeId);
        }

        String insertStepSql = """
                INSERT INTO dispatch_route_steps (
                    route_id, step_order, leg_type, node_id,
                    cumulative_distance_km, cumulative_minutes
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(insertStepSql)) {
            for (DispatchRouteStep step : steps) {
                step.setRouteId(routeId);
                ps.setLong(1, routeId);
                ps.setInt(2, step.getStepOrder());
                ps.setString(3, step.getLegType().name());
                ps.setLong(4, step.getNodeId());
                ps.setBigDecimal(5, BigDecimal.valueOf(step.getCumulativeDistanceKm()).setScale(2, RoundingMode.HALF_UP));
                ps.setBigDecimal(6, BigDecimal.valueOf(step.getCumulativeMinutes()).setScale(2, RoundingMode.HALF_UP));
                ps.addBatch();
            }
            ps.executeBatch();
        }
        route.setSteps(steps);
        return routeId;
    }

    public Optional<DispatchRoute> findByAssignmentId(Connection conn, long assignmentId) throws SQLException {
        String sql = ROUTE_SELECT + " WHERE dr.assignment_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, assignmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                DispatchRoute route = mapRoute(rs);
                route.setSteps(findStepsByRouteId(conn, route.getRouteId()));
                return Optional.of(route);
            }
        }
    }

    public List<DispatchRouteStep> findStepsByRouteId(Connection conn, long routeId) throws SQLException {
        String sql = """
                SELECT s.route_id, s.step_order, s.leg_type, s.node_id,
                       rn.node_code, rn.node_name,
                       s.cumulative_distance_km, s.cumulative_minutes
                FROM dispatch_route_steps s
                JOIN road_nodes rn ON rn.node_id = s.node_id
                WHERE s.route_id = ?
                ORDER BY s.step_order ASC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, routeId);
            try (ResultSet rs = ps.executeQuery()) {
                List<DispatchRouteStep> steps = new ArrayList<>();
                while (rs.next()) {
                    DispatchRouteStep step = new DispatchRouteStep();
                    step.setRouteId(rs.getLong("route_id"));
                    step.setStepOrder(rs.getInt("step_order"));
                    step.setLegType(DaoHelper.getEnum(rs, "leg_type", RouteLegType.class));
                    step.setNodeId(rs.getLong("node_id"));
                    step.setNodeCode(rs.getString("node_code"));
                    step.setNodeName(rs.getString("node_name"));
                    step.setCumulativeDistanceKm(rs.getDouble("cumulative_distance_km"));
                    step.setCumulativeMinutes(rs.getDouble("cumulative_minutes"));
                    steps.add(step);
                }
                return steps;
            }
        }
    }

    private DispatchRoute mapRoute(ResultSet rs) throws SQLException {
        DispatchRoute route = new DispatchRoute();
        route.setRouteId(rs.getLong("route_id"));
        route.setAssignmentId(rs.getLong("assignment_id"));
        route.setOriginNodeId(rs.getLong("origin_node_id"));
        route.setOriginNodeName(rs.getString("origin_node_name"));
        route.setSceneNodeId(rs.getLong("scene_node_id"));
        route.setSceneNodeName(rs.getString("scene_node_name"));
        route.setHospitalNodeId(DaoHelper.getNullableLong(rs, "hospital_node_id"));
        route.setHospitalNodeName(rs.getString("hospital_node_name"));
        route.setTotalDistanceKm(rs.getDouble("total_distance_km"));
        route.setEstimatedMinutes(rs.getDouble("estimated_minutes"));
        route.setComputedAt(DaoHelper.getInstant(rs, "computed_at"));
        return route;
    }
}
