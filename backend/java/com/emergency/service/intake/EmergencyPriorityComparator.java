package com.emergency.service.intake;

import com.emergency.model.entity.EmergencyCase;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Authoritative Priority-Based Scheduling with strict FIFO tie-breaking:
 * 1) Higher emergency severity_level (5 CRITICAL -> 1 MINOR) always takes precedence.
 * 2) Equal severity ties break strictly FIFO by created_at ASC, then case_id ASC.
 */
public final class EmergencyPriorityComparator implements Comparator<EmergencyCase> {

    public static final EmergencyPriorityComparator INSTANCE = new EmergencyPriorityComparator();

    private EmergencyPriorityComparator() {
    }

    @Override
    public int compare(EmergencyCase a, EmergencyCase b) {
        int byPriorityDesc = Integer.compare(b.getSeverityLevel(), a.getSeverityLevel());
        if (byPriorityDesc != 0) {
            return byPriorityDesc;
        }
        int byArrivalFifo = Comparator.nullsLast(java.time.Instant::compareTo)
                .compare(a.getCreatedAt(), b.getCreatedAt());
        if (byArrivalFifo != 0) {
            return byArrivalFifo;
        }
        return Long.compare(a.getCaseId(), b.getCaseId());
    }

    public static List<EmergencyCase> orderWithPriorityQueue(List<EmergencyCase> cases) {
        if (cases == null || cases.isEmpty()) {
            return List.of();
        }
        PriorityQueue<EmergencyCase> pq = new PriorityQueue<>(cases.size(), INSTANCE);
        pq.addAll(cases);
        List<EmergencyCase> ordered = new ArrayList<>(cases.size());
        while (!pq.isEmpty()) {
            ordered.add(pq.poll());
        }
        return ordered;
    }
}
