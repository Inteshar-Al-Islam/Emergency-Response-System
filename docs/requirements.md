# Requirements Specification

## 1. Product Vision
Centralized desktop Emergency Response & Ambulance Dispatch Management System for the **Dhaka Control Center** covering **Dhaka Metro**, **Mirpur**, and **Savar**. Supports unified intake from Public App Users and Telephone Call Operators, severity-based prioritization, concurrency-safe ambulance dispatch, field operational tracking, hospital directory management, account misuse investigation, and persistent audit trails.

## 2. User Roles
- **Public User (`PUBLIC_USER`):** Self-registers and logs in, submits ambulance requests (for self or another patient), tracks live status and history, and cancels eligible own requests prior to dispatch movement.
- **Call Operator (`CALL_OPERATOR`):** Registers telephone hotline emergencies without requiring an app user account, detects possible duplicates, and flags suspicious caller/request patterns.
- **Dispatcher (`DISPATCHER`):** Reviews the shared emergency queue ordered by severity and submission time, confirms/adjusts operational severity, assigns or reassigns suitable available ambulances, sees account risk warnings, marks cases unavailable or reopens them, and closes completed cases.
- **Ambulance Personnel (`AMBULANCE_PERSONNEL`):** Views assigned vehicle and active emergency case, acknowledges dispatch, progresses field statuses (`En Route -> Arrived -> Patient Picked Up -> Hospital Arrival`), completes transport or reports inability to respond, and views operational history.
- **Admin (`ADMIN`):** Manages user and staff accounts (activation/deactivation), fleet vehicles and assigned personnel, hospitals, suspicious account investigations (`misuse_records`), app-privilege suspension/reactivation, audit logs, and summary reports.

## 3. Functional Requirements
- **FR-01 Unified Emergency Queue:** Both `APP` and `PHONE` requests persist in `emergency_cases` and share one prioritized dispatch queue.
- **FR-02 Severity Prioritization:** Severity levels `1` (Minor) through `5` (Critical). Queue orders highest severity first, then earliest `created_at`. Every severity adjustment records `case_status_history` and `audit_logs`.
- **FR-03 Concurrency-Safe Dispatch:** Ambulance assignment uses InnoDB transactions with `SELECT ... FOR UPDATE` row locking plus DB-level virtual generated unique constraints so an ambulance cannot hold two simultaneous active assignments.
- **FR-04 Separate Case & Assignment Lifecycles:** Emergency case progression (`emergency_cases` / `case_status_history`) and vehicle dispatch execution (`ambulance_assignments` / `assignment_status_history`) are tracked independently.
- **FR-05 Risk & Safety Policy:** Suspicious flags raise risk to `YELLOW` (`PENDING_REVIEW`) for Admin review. Three confirmed misuse incidents within 30 days escalate risk to `RED` (warning-only). `RED` never blocks or auto-rejects emergencies. Only Admin suspension (`SUSPENDED`) blocks new `APP` requests while preserving `PHONE` hotline eligibility.
- **FR-06 Deactivation vs Deletion:** Historical records are preserved; deactivated staff/accounts and inactive vehicles/hospitals are blocked from new operations without deleting historical references.

## 4. Non-Functional Requirements & Explicit Non-Goals
- **NFR-01:** BCrypt password hashing (`cost = 12`), centralized service-layer authorization, prepared SQL statements, externalized DB credentials.
- **NFR-02:** Clear loading, empty, error, success, disabled, and validation states in JavaFX UI; non-blocking async service calls.
- **Non-Goals:** No Spring Boot/microservices, no AI diagnosis/automatic punishment, no live GPS/traffic simulation, no NID/SMS external gateways.
