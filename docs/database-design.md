# Database Design & Engineering Concepts Mapping

## 1. Engine & Compatibility
- Target database: `ers_control_center` (self-contained embedded MariaDB 11.4.5 InnoDB at runtime; external MySQL 8.0+ / MariaDB 10.11+ compatible).
- Storage Engine: **`ENGINE=InnoDB`**, charset `utf8mb4`, collation `utf8mb4_unicode_ci` across all **17 tables**.
- DDL & seed scripts: [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql), [indexes.sql](file:///d:/ERS/backend/database/sql/indexes.sql), [sample-data.sql](file:///d:/ERS/backend/database/sql/sample-data.sql), and [seed-road-network.sql](file:///d:/ERS/backend/database/sql/seed-road-network.sql).

---

## 2. Entity Relationship (ER) Diagram

```mermaid
erDiagram
    roles ||--o{ users : "assigns role (RESTRICT)"
    users ||--o| user_profiles : "has profile (CASCADE)"
    users ||--o| account_risk : "tracks risk (CASCADE)"
    users ||--o| ambulance_personnel : "crew account (RESTRICT)"
    users ||--o{ emergency_cases : "requests via APP (RESTRICT)"
    users ||--o{ emergency_cases : "registers PHONE (RESTRICT)"
    users ||--o{ ambulance_assignments : "dispatches (RESTRICT)"
    users ||--o{ misuse_records : "subject/reporter/reviewer"
    users ||--o{ audit_logs : "performs (SET NULL)"

    hospitals ||--o{ emergency_cases : "receives patient (SET NULL)"
    hospitals ||--o{ ambulance_assignments : "destination (SET NULL)"
    hospitals ||--o{ road_nodes : "hospital gate (SET NULL)"

    ambulance_personnel ||--o{ ambulances : "operates (SET NULL)"
    ambulance_personnel ||--o{ ambulance_assignments : "crew member (SET NULL)"

    road_nodes ||--o{ road_edges : "origin/dest edges (CASCADE)"
    road_nodes ||--o{ ambulances : "base station (SET NULL)"
    road_nodes ||--o{ emergency_cases : "nearest scene node (SET NULL)"
    road_nodes ||--o{ dispatch_routes : "origin/scene (RESTRICT)"
    road_nodes ||--o{ dispatch_route_steps : "waypoint node (RESTRICT)"

    emergency_cases ||--o{ case_status_history : "status audit (CASCADE)"
    emergency_cases ||--o{ ambulance_assignments : "dispatched via (RESTRICT)"
    emergency_cases ||--o{ misuse_records : "flagged incident (SET NULL)"

    ambulances ||--o{ ambulance_assignments : "assigned unit (RESTRICT)"

    ambulance_assignments ||--o{ assignment_status_history : "progress audit (CASCADE)"
    ambulance_assignments ||--o| dispatch_routes : "shortest route (CASCADE)"

    dispatch_routes ||--|{ dispatch_route_steps : "ordered path nodes (CASCADE)"
```

---

## 3. Normalization (1NF, 2NF, 3NF)

1. **First Normal Form (1NF):**
   - Every table has a Primary Key and stores strictly atomic, single-valued columns (no comma-separated IDs or repeating column groups).
   - Computed Dijkstra routes do not store delimited node strings (`"A -> B -> C"`) as persisted data; each node in a path is stored as an atomic row in `dispatch_route_steps (route_id, step_order, leg_type, node_id, cumulative_distance_km, cumulative_minutes)`.
2. **Second Normal Form (2NF):**
   - No non-key attribute depends on only part of any composite candidate or primary key:
     - `dispatch_route_steps` uses composite PK `(route_id, step_order)`; `leg_type`, `node_id`, `cumulative_distance_km`, and `cumulative_minutes` depend on the full `(route_id, step_order)` pair.
     - `road_edges` enforces `UNIQUE uk_road_edge_pair (from_node_id, to_node_id)`; `road_name`, `distance_km`, `travel_time_minutes`, and `traffic_status` depend on both `from_node_id` and `to_node_id`.
3. **Third Normal Form (3NF):**
   - Zero transitive non-key dependencies (`PK -> A -> B`):
     - `users` stores `role_id` only (`role_name` & `description` live in `roles`).
     - `user_profiles` separates optional address/ICE metadata from authentication credentials in `users`.
     - `ambulances` stores `assigned_personnel_id` & `base_node_id` (crew names/employee codes/node names are resolved via `SQL JOIN`, never duplicated).
     - `dispatch_route_steps` stores `node_id` only (node names/zones come from `road_nodes`).
     - `emergency_cases` references `destination_hospital_id` & `nearest_node_id` by FK while capturing immutable point-in-time caller/patient details at intake (`caller_name`, `caller_phone`, `location`).

---

## 4. Tables Overview (17 InnoDB Tables)
1. `roles` — Fixed 5 roles (`PUBLIC_USER`, `CALL_OPERATOR`, `DISPATCHER`, `AMBULANCE_PERSONNEL`, `ADMIN`).
2. `users` — Credentials (`password_hash`), unique `phone`, unique nullable `email`, `role_id`, `account_status`.
3. `user_profiles` — Personal defaults (`default_zone`, `address_line`, emergency contact).
4. `hospitals` — Receiving hospital directory (`operational_zone`, `hospital_type`, `active_status`).
5. `road_nodes` — Dhaka Control Center graph vertices (`ZONE_HUB`, `INTERSECTION`, `HOSPITAL_GATE`).
6. `road_edges` — Directed weighted road links (`distance_km`, `travel_time_minutes`, `traffic_status`).
7. `ambulance_personnel` — Staff profile linked 1:1 to `users` (`employee_code`, `qualification_level`, `employment_status`).
8. `ambulances` — Fleet vehicles (`registration_number`, `ambulance_type`, `operational_zone`, `operational_status`, `assigned_personnel_id`, `base_node_id`).
9. `emergency_cases` — Shared queue for `APP` and `PHONE` cases (`case_code`, `severity_level`, `operational_zone`, `nearest_node_id`, `case_status`, `destination_hospital_id`, `suspicious_flagged`).
10. `case_status_history` — Audit trail of every case status and severity change.
11. `ambulance_assignments` — Dispatch link using virtual generated columns `active_ambulance_id` / `active_case_id` (`UNIQUE`) to prevent double-booking at DB level alongside `FOR UPDATE` row locks.
12. `dispatch_routes` — Computed Dijkstra shortest-path summary persisted atomically with each assignment.
13. `dispatch_route_steps` — Normalized 1NF/2NF/3NF ordered node hops (`TO_SCENE`, `TO_HOSPITAL`) with cumulative km and ETA minutes.
14. `assignment_status_history` — Audit trail of every assignment transition/reassignment/abort.
15. `account_risk` — Current user risk state (`GREEN`, `YELLOW`, `RED`, `SUSPENDED`), `confirmed_misuse_count`, `review_status`.
16. `misuse_records` — Investigated misuse incidents and Admin review decisions.
17. `audit_logs` — Immutable operational and administrative audit trail.

---

## 5. Scenario Mapping of All 22 Database & CS Concepts

| # | Concept | Where Applied in ERS Scenario | Implementation Reference |
|---|---|---|---|
| 1 | **ER Diagram** | Models all 17 entities, 1:1 / 1:N / graph relationships, and referential actions | Section 2 above |
| 2 | **1NF** | Atomic fields on every table; normalized step rows in `dispatch_route_steps` | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 3 | **2NF** | Full key dependencies on `dispatch_route_steps(route_id, step_order)` & `road_edges(from_node_id, to_node_id)` | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 4 | **3NF** | Separates `roles`, `user_profiles`, `hospitals`, `ambulance_personnel`, `road_nodes` via FKs | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 5 | **ACID Properties** | Atomic multi-table dispatch/reassignment/intake, `FOR UPDATE` locks, DB constraints, InnoDB durability | [TransactionManager.java](file:///d:/ERS/backend/java/com/emergency/config/TransactionManager.java), [DispatchService.java](file:///d:/ERS/backend/java/com/emergency/service/dispatch/DispatchService.java) |
| 6 | **Primary Key (PK)** | Single surrogate `BIGINT AUTO_INCREMENT PK` on entities + composite `(route_id, step_order)` PK on steps | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 7 | **Foreign Key (FK)** | Links cases, users, roles, fleet, hospitals, assignments, road graph, routes, and audit history | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 8 | **CHECK Constraint** | Enforces severity `1..5`, age `0..130`, `APP`/`PHONE` actor rules, non-negative misuse counts, positive edge km/minutes & distinct endpoints | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 9 | **ENUM** | Fixed domain vocabularies (`account_status`, `operational_zone`, `ambulance_type`, `case_status`, `assignment_status`, `risk_level`, `traffic_status`, `node_type`, `leg_type`, etc.) | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 10 | **CASCADE** | Auto-deletes dependent profile/risk rows (`user_profiles`, `account_risk`), history (`case_status_history`, `assignment_status_history`), map links (`road_edges`), and route details (`dispatch_routes`, `dispatch_route_steps`) | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 11 | **RESTRICT** | Prevents deleting referenced `roles`, staff/caller `users`, assigned `ambulances`/`emergency_cases`, or `road_nodes` used in dispatch routes | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 12 | **SET NULL** | Preserves history/logs/cases if an optional `hospital`, `personnel`, `base_node_id`, `nearest_node_id`, or `reviewer` is removed | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
| 13 | **SQL JOIN** | Enriches views via `JOIN`/`LEFT JOIN` across DAOs (`EmergencyCaseDao`, `AmbulanceAssignmentDao`, `AmbulanceDao`, `RoadNetworkDao`, `DispatchRouteDao`, etc.) | [EmergencyCaseDao.java](file:///d:/ERS/backend/java/com/emergency/dao/intake/EmergencyCaseDao.java), [DispatchRouteDao.java](file:///d:/ERS/backend/java/com/emergency/dao/routing/DispatchRouteDao.java) |
| 14 | **Database Transactions** | Explicit `conn.setAutoCommit(false)` transaction boundaries wrapping multi-step operations | [TransactionManager.java](file:///d:/ERS/backend/java/com/emergency/config/TransactionManager.java) |
| 15 | **COMMIT** | Commits atomic dispatch, route persistence, case updates, and SQL script execution only when all steps succeed | [TransactionManager.java](file:///d:/ERS/backend/java/com/emergency/config/TransactionManager.java#L35) |
| 16 | **ROLLBACK** | Rolls back partial writes automatically on `AppException`, `SQLException`, or `RuntimeException` | [TransactionManager.java](file:///d:/ERS/backend/java/com/emergency/config/TransactionManager.java#L38-L80) |
| 17 | **Priority-Based Scheduling** | Orders shared queue strictly by `severity_level DESC` (`5 CRITICAL` before lower urgencies) via SQL + Java `PriorityQueue` | [EmergencyPriorityComparator.java](file:///d:/ERS/backend/java/com/emergency/service/intake/EmergencyPriorityComparator.java), [EmergencyPriorityService.java](file:///d:/ERS/backend/java/com/emergency/service/intake/EmergencyPriorityService.java) |
| 18 | **FIFO** | Breaks ties within equal `severity_level` strictly by earliest `created_at ASC, case_id ASC` | [EmergencyPriorityComparator.java](file:///d:/ERS/backend/java/com/emergency/service/intake/EmergencyPriorityComparator.java), [EmergencyCaseDao.java](file:///d:/ERS/backend/java/com/emergency/dao/intake/EmergencyCaseDao.java#L103-L109) |
| 19 | **Dijkstra's Shortest Path** | Computes minimum traffic-weighted ETA & km across `road_nodes` / `road_edges` (avoiding `BLOCKED` roads), ranks nearest available ambulances, and saves normalized route steps | [DijkstraRouter.java](file:///d:/ERS/backend/java/com/emergency/service/routing/DijkstraRouter.java), [RouteOptimizationService.java](file:///d:/ERS/backend/java/com/emergency/service/routing/RouteOptimizationService.java), [DispatcherDashboardController.java](file:///d:/ERS/frontend/java/com/emergency/controller/dashboard/DispatcherDashboardController.java) |
| 20 | **JDBC** | Direct MariaDB/MySQL connectivity via `DriverManager`, `Connection`, `ResultSet`, and explicit row locks (`FOR UPDATE`) | [JdbcConnectionProvider.java](file:///d:/ERS/backend/java/com/emergency/config/JdbcConnectionProvider.java) |
| 21 | **Prepared Statements** | Parameterized `?` `PreparedStatement` queries across every DAO preventing SQL injection | `backend/java/com/emergency/dao/*` |
| 22 | **MySQL InnoDB Storage Engine** | All 17 tables use `ENGINE=InnoDB` supporting ACID, foreign keys, MVCC, and row-level `FOR UPDATE` locking | [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql) |
