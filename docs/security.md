# Security & Privacy Specification

## 1. Authentication
- Passwords hashed with BCrypt (`at.favre.lib:bcrypt`, cost factor `12`). Plaintext passwords are never persisted or logged.
- Login verifies credentials via generic error messaging (`"Invalid credentials."`) without leaking whether phone/email exists.
- `DEACTIVATED` accounts are blocked at login while preserving historical records.
- `SUSPENDED` public accounts may view historical cases and their restriction explanation in read-only mode, while `EmergencyService` denies new `APP` request submissions.
- Logout clears `SessionContext` immediately.

## 2. Centralized Authorization
- `AuthorizationGuard` in the service layer verifies authenticated user, active status, role membership, and resource ownership (e.g., Public User may only view/cancel their own `APP` case).
- UI button disabling is purely advisory; every authoritative check executes inside services.

## 3. Database & Credential Hygiene
- `DatabaseConfig` reads `ERS_DB_URL`, `ERS_DB_USER`, `ERS_DB_PASSWORD`, or an external/untracked `config/db.properties` file (`db.properties` is excluded via `.gitignore`; only `db.properties.example` is tracked).
- All DAO queries use JDBC `PreparedStatement` with bound parameters and `try-with-resources`.
- SQL error details and stack traces are logged internally without exposing SQL/credential internals in user alerts.

## 4. Data Minimization & Privacy
- Risk investigation records (`misuse_records`, `account_risk`) are accessible only to `ADMIN` and summarized as non-blocking warning indicators (`YELLOW`/`RED`) to `DISPATCHER`/`CALL_OPERATOR`.
- Aggregated `ReportService` summaries omit unnecessary patient contact details and never expose password hashes.
