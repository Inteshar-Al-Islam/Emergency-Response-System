package com.emergency.dao.routing;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.RoadEdge;
import com.emergency.model.entity.RoadNode;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RoadNodeType;
import com.emergency.model.enums.TrafficStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC persistence for Dhaka road graph nodes and weighted directed segments.
 */
public class RoadNetworkDao {

    private static final String NODE_SELECT = """
            SELECT rn.node_id, rn.node_code, rn.node_name, rn.operational_zone,
                   rn.node_type, rn.hospital_id, h.hospital_name
            FROM road_nodes rn
            LEFT JOIN hospitals h ON h.hospital_id = rn.hospital_id
            """;

    private static final String EDGE_SELECT = """
            SELECT re.edge_id, re.from_node_id, fn.node_name AS from_node_name,
                   re.to_node_id, tn.node_name AS to_node_name,
                   re.road_name, re.distance_km, re.travel_time_minutes, re.traffic_status
            FROM road_edges re
            JOIN road_nodes fn ON fn.node_id = re.from_node_id
            JOIN road_nodes tn ON tn.node_id = re.to_node_id
            """;

    public List<RoadNode> findAllNodes(Connection conn) throws SQLException {
        String sql = NODE_SELECT + " ORDER BY rn.operational_zone ASC, rn.node_id ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<RoadNode> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapNode(rs));
            }
            return list;
        }
    }

    public Optional<RoadNode> findNodeById(Connection conn, long nodeId) throws SQLException {
        String sql = NODE_SELECT + " WHERE rn.node_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, nodeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapNode(rs)) : Optional.empty();
            }
        }
    }

    public Optional<RoadNode> findHospitalGateNode(Connection conn, long hospitalId) throws SQLException {
        String sql = NODE_SELECT + " WHERE rn.hospital_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, hospitalId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapNode(rs)) : Optional.empty();
            }
        }
    }

    public Optional<RoadNode> findZoneHubNode(Connection conn, OperationalZone zone) throws SQLException {
        String sql = NODE_SELECT
                + " WHERE rn.operational_zone = ? ORDER BY CASE WHEN rn.node_type = 'ZONE_HUB' THEN 0 ELSE 1 END, rn.node_id ASC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, zone.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapNode(rs)) : Optional.empty();
            }
        }
    }

    public List<RoadEdge> findAllEdges(Connection conn) throws SQLException {
        String sql = EDGE_SELECT + " ORDER BY re.from_node_id ASC, re.to_node_id ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<RoadEdge> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapEdge(rs));
            }
            return list;
        }
    }

    public void updateTrafficStatus(Connection conn, long fromNodeId, long toNodeId, TrafficStatus status)
            throws SQLException {
        String sql = "UPDATE road_edges SET traffic_status = ? WHERE from_node_id = ? AND to_node_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, fromNodeId);
            ps.setLong(3, toNodeId);
            ps.executeUpdate();
        }
    }

    private RoadNode mapNode(ResultSet rs) throws SQLException {
        RoadNode node = new RoadNode();
        node.setNodeId(rs.getLong("node_id"));
        node.setNodeCode(rs.getString("node_code"));
        node.setNodeName(rs.getString("node_name"));
        node.setOperationalZone(DaoHelper.getEnum(rs, "operational_zone", OperationalZone.class));
        node.setNodeType(DaoHelper.getEnum(rs, "node_type", RoadNodeType.class));
        node.setHospitalId(DaoHelper.getNullableLong(rs, "hospital_id"));
        node.setHospitalName(rs.getString("hospital_name"));
        return node;
    }

    private RoadEdge mapEdge(ResultSet rs) throws SQLException {
        RoadEdge edge = new RoadEdge();
        edge.setEdgeId(rs.getLong("edge_id"));
        edge.setFromNodeId(rs.getLong("from_node_id"));
        edge.setFromNodeName(rs.getString("from_node_name"));
        edge.setToNodeId(rs.getLong("to_node_id"));
        edge.setToNodeName(rs.getString("to_node_name"));
        edge.setRoadName(rs.getString("road_name"));
        edge.setDistanceKm(rs.getDouble("distance_km"));
        edge.setTravelTimeMinutes(rs.getDouble("travel_time_minutes"));
        edge.setTrafficStatus(DaoHelper.getEnum(rs, "traffic_status", TrafficStatus.class));
        return edge;
    }
}
