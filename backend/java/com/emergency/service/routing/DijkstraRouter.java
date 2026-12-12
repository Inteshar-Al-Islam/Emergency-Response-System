package com.emergency.service.routing;

import com.emergency.model.entity.RoadEdge;
import com.emergency.model.entity.RoadNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Pure Dijkstra shortest-path solver over weighted directed Dhaka road network edges.
 * Uses effective traffic-weighted travel minutes as primary cost and physical km as tie-breaker,
 * skipping any segments marked BLOCKED.
 */
public final class DijkstraRouter {

    private static final double EPSILON = 1e-6;

    private DijkstraRouter() {
    }

    public record ShortestPathResult(
            List<RoadNode> nodes,
            List<RoadEdge> edges,
            double totalDistanceKm,
            double estimatedMinutes
    ) {
    }

    private record QueueState(long nodeId, double minutes, double distanceKm) {
    }

    public static Map<Long, List<RoadEdge>> buildAdjacency(List<RoadEdge> edges) {
        Map<Long, List<RoadEdge>> adjacency = new HashMap<>();
        for (RoadEdge edge : edges) {
            adjacency.computeIfAbsent(edge.getFromNodeId(), k -> new ArrayList<>()).add(edge);
        }
        return adjacency;
    }

    public static Optional<ShortestPathResult> findShortestPath(
            Map<Long, RoadNode> nodesById,
            Map<Long, List<RoadEdge>> adjacency,
            long sourceNodeId,
            long targetNodeId) {
        RoadNode source = nodesById.get(sourceNodeId);
        RoadNode target = nodesById.get(targetNodeId);
        if (source == null || target == null) {
            return Optional.empty();
        }
        if (sourceNodeId == targetNodeId) {
            return Optional.of(new ShortestPathResult(List.of(source), List.of(), 0.0, 0.0));
        }

        Map<Long, Double> bestMinutes = new HashMap<>();
        Map<Long, Double> bestKm = new HashMap<>();
        Map<Long, RoadEdge> previousEdge = new HashMap<>();
        Set<Long> settled = new HashSet<>();

        PriorityQueue<QueueState> pq = new PriorityQueue<>(
                Comparator.comparingDouble(QueueState::minutes)
                        .thenComparingDouble(QueueState::distanceKm)
                        .thenComparingLong(QueueState::nodeId));

        bestMinutes.put(sourceNodeId, 0.0);
        bestKm.put(sourceNodeId, 0.0);
        pq.add(new QueueState(sourceNodeId, 0.0, 0.0));

        while (!pq.isEmpty()) {
            QueueState current = pq.poll();
            long u = current.nodeId();
            if (!settled.add(u)) {
                continue;
            }
            if (u == targetNodeId) {
                break;
            }

            List<RoadEdge> outgoing = adjacency.getOrDefault(u, List.of());
            for (RoadEdge edge : outgoing) {
                if (!edge.isPassable()) {
                    continue;
                }
                long v = edge.getToNodeId();
                if (settled.contains(v) || !nodesById.containsKey(v)) {
                    continue;
                }
                double nextMinutes = current.minutes() + edge.effectiveTravelMinutes();
                double nextKm = current.distanceKm() + edge.getDistanceKm();

                double prevBestMin = bestMinutes.getOrDefault(v, Double.POSITIVE_INFINITY);
                double prevBestKm = bestKm.getOrDefault(v, Double.POSITIVE_INFINITY);

                boolean betterMinutes = nextMinutes + EPSILON < prevBestMin;
                boolean tiedMinutesShorterKm = Math.abs(nextMinutes - prevBestMin) <= EPSILON && nextKm + EPSILON < prevBestKm;
                if (betterMinutes || tiedMinutesShorterKm) {
                    bestMinutes.put(v, nextMinutes);
                    bestKm.put(v, nextKm);
                    previousEdge.put(v, edge);
                    pq.add(new QueueState(v, nextMinutes, nextKm));
                }
            }
        }

        if (!previousEdge.containsKey(targetNodeId)) {
            return Optional.empty();
        }

        List<RoadEdge> pathEdges = new ArrayList<>();
        List<RoadNode> pathNodes = new ArrayList<>();
        long cursor = targetNodeId;
        pathNodes.add(target);
        while (cursor != sourceNodeId) {
            RoadEdge via = previousEdge.get(cursor);
            if (via == null) {
                return Optional.empty();
            }
            pathEdges.add(via);
            cursor = via.getFromNodeId();
            RoadNode fromNode = nodesById.get(cursor);
            if (fromNode == null) {
                return Optional.empty();
            }
            pathNodes.add(fromNode);
        }
        Collections.reverse(pathEdges);
        Collections.reverse(pathNodes);

        return Optional.of(new ShortestPathResult(
                List.copyOf(pathNodes),
                List.copyOf(pathEdges),
                bestKm.get(targetNodeId),
                bestMinutes.get(targetNodeId)
        ));
    }
}
