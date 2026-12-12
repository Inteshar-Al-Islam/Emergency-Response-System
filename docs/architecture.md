# System Architecture

## 1. Layered Design
```text
JavaFX Controllers (com.emergency.controller)  -- UI binding, async execution, user feedback only
        |
        v
Service Layer (com.emergency.service)           -- Business rules, AuthorizationGuard, transactions
        |
        v
DAO Layer (com.emergency.dao)                   -- PreparedStatements, JDBC mapping, FOR UPDATE locks
        |
        v
InnoDB Database (ers_control_center)            -- MariaDB 10.11 / MySQL 8.0 relational store
```

## 2. Directory & Package Responsibilities
- **Frontend (`frontend/`)**:
  - `com.emergency`: `Main`, `EmergencyApp` (`com.emergency.util`: `AsyncTaskRunner`, `DateTimeUtil`).
  - `com.emergency.controller.auth`: `LoginController`, `RegisterController`.
  - `com.emergency.controller.dashboard`: `PublicDashboardController`, `OperatorDashboardController`, `DispatcherDashboardController`, `PersonnelDashboardController`, `AdminDashboardController`, `RoleViewController`.
  - `com.emergency.controller.common`: `MainShellController`, `SceneNavigator`, `UiHelpers`.
  - `frontend/resources/`: JavaFX views (`fxml/auth/`, `fxml/dashboard/`, `fxml/shell/`) and stylesheet (`css/app.css`).
- **Backend (`backend/`)**:
  - `com.emergency.config`: External `db.properties` + `ERS_DB_*` environment configuration, `ConnectionProvider`, `TransactionManager`, `EmbeddedDatabaseManager`, `SqlScriptRunner`, `AppContext` wiring.
  - `com.emergency.model.entity` & `com.emergency.model.enums`: Separated domain entities (`18`) and fixed enums (`19`).
  - `com.emergency.security`: `PasswordHasher` (BCrypt), `SessionContext` (authenticated user + role), `AuthorizationGuard`.
  - `com.emergency.validation`: `InputValidator` for boundary and format validation.
  - `com.emergency.exception`: Typed domain exceptions (`ValidationException`, `AuthenticationException`, `AuthorizationException`, `BusinessRuleException`, `ConcurrencyConflictException`, `NotFoundException`, `DataAccessException`).
  - `com.emergency.dao.{common,auth,intake,dispatch,routing,governance}`: Pure JDBC persistence classes using `try-with-resources` and parameterized queries (`CaseCodeGenerator` in `com.emergency.util`).
  - `com.emergency.service`:
    - `auth/`: `AuthenticationService`, `UserService`
    - `intake/`: `EmergencyService`, `EmergencyPriorityService`, `EmergencyPriorityComparator`, `TelephoneRegistrationService`
    - `dispatch/`: `DispatchService`, `AmbulanceService`, `AmbulanceOperationService`, `HospitalService`
    - `routing/`: `DijkstraRouter`, `RouteOptimizationService`
    - `governance/`: `AccountRiskService`, `ReportService`, `AuditService`
  - `backend/database/`: `sql/` (DDL, indexes, seeds), `scripts/` (PowerShell backup/restore tools), `backups/`.
  - `backend/test/java/`: JUnit 5 unit and integration tests.

## 3. Architectural Rules
1. JavaFX controllers contain **zero SQL** and **zero authoritative business or permission logic**.
2. Multi-step state mutations (registration, case creation, dispatch, reassignment, status updates, risk reviews) run inside explicit JDBC transactions (`autoCommit = false`).
3. Exceptions are surfaced cleanly to the presentation layer without leaking SQL details or credentials.
