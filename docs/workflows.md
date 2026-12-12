# Operational Workflows & State Machines

## 1. Emergency Case Lifecycle (`emergency_cases.case_status`)
```text
SUBMITTED
   |-- [Dispatcher review / priority check] --> UNDER_REVIEW
   '-- [Public user permitted cancel]     --> CANCELLED

UNDER_REVIEW
   |-- [Dispatcher assigns ambulance]      --> AMBULANCE_ASSIGNED
   |-- [No suitable ambulance available]   --> UNAVAILABLE
   '-- [Public/Dispatcher cancel]          --> CANCELLED

UNAVAILABLE
   '-- [Dispatcher reopens review]         --> UNDER_REVIEW

AMBULANCE_ASSIGNED
   |-- [Personnel marks En Route]          --> EN_ROUTE
   |-- [Personnel reports inability]       --> UNDER_REVIEW (active assignment -> ABORTED)
   |-- [Dispatcher reassigns ambulance]    --> AMBULANCE_ASSIGNED (old assignment -> REASSIGNED; new -> ASSIGNED)
   '-- [Public/Dispatcher cancel]          --> CANCELLED (active assignment -> CANCELLED, ambulance -> AVAILABLE)

EN_ROUTE
   |-- [Personnel marks Arrived]           --> ARRIVED
   |-- [Personnel reports inability]       --> UNDER_REVIEW (active assignment -> ABORTED)
   '-- [Dispatcher reassigns ambulance]    --> AMBULANCE_ASSIGNED (old assignment -> REASSIGNED; new -> ASSIGNED)

ARRIVED --> PATIENT_PICKED_UP --> HOSPITAL_ARRIVAL --> COMPLETED
```

## 2. Ambulance Assignment Lifecycle (`ambulance_assignments.assignment_status`)
- Active states (`released_at IS NULL`): `ASSIGNED -> ACKNOWLEDGED -> EN_ROUTE -> ARRIVED -> PATIENT_PICKED_UP -> HOSPITAL_ARRIVAL`
- Terminal states (`released_at IS NOT NULL`): `COMPLETED`, `REASSIGNED`, `ABORTED`, `CANCELLED`

## 3. Ambulance Operational Status (`ambulances.operational_status`)
- `AVAILABLE` <-> `ASSIGNED` -> `EN_ROUTE` -> `AT_SCENE` -> `TRANSPORTING_PATIENT` -> `AVAILABLE` (on completion/cancel/reassign/abort) or `OUT_OF_SERVICE` (if vehicle mechanical abort or Admin/Dispatcher maintenance toggle).

## 4. Account Risk Workflow
- `GREEN` -> `YELLOW` (`PENDING_REVIEW`) when flagged suspicious by Call Operator / Dispatcher or automatic suspicion pattern (e.g. >= 3 cancellations in 7 days).
- `ADMIN` investigates via `misuse_records`:
  - `UNCONFIRMED` / `CLEARED`: may return `YELLOW` -> `GREEN` if no recent confirmed misuse.
  - `CONFIRMED_MISUSE`: increments confirmed misuse; >= 3 confirmed incidents in 30 days sets `RED` (warning-only).
  - `SUSPEND_APP`: sets `risk_level = SUSPENDED` and `users.account_status = SUSPENDED` (blocks new `APP` requests, preserves `PHONE` access and read-only history).
  - Admin reactivation restores `ACTIVE` + `GREEN` (`RESOLVED`) with full audit log.
