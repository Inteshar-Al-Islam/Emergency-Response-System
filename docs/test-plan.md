# Test Plan & Acceptance Criteria

## 1. Test Levels (Maven + JUnit 5)
1. **Unit Tests (`validation/`, `security/`, `service/`):** Input validation rules, BCrypt hashing/verification, severity priority comparator, permitted case & assignment state transitions.
2. **DAO Tests (`dao/`):** CRUD, constraints, foreign-key integrity, and history persistence against `ers_control_center`.
3. **Service Integration Tests (`service/`):** End-to-end `APP` and `PHONE` shared queue creation, severity override auditing, duplicate prevention, hospital linking, personnel field lifecycle, inability-to-respond, reassignment, and cancellation rollback.
4. **Security & Risk Tests:** Role permission enforcement, `DEACTIVATED` login rejection, `SUSPENDED` app block + telephone channel continuity, `RED` flag non-blocking emergency review, Admin misuse decision + audit log verification.
5. **Concurrency Acceptance Test (`DispatchServiceConcurrencyTest`):** Two concurrent threads (`ExecutorService` + `CountDownLatch`) racing to dispatch the same available ambulance to two different eligible cases.
   - **Pass Criteria:** Exactly **1** assignment succeeds (`ASSIGNED`), **1** receives `ConcurrencyConflictException`, zero partial updates remain on the losing case, and `ambulance_assignments` holds at most **1** row with `released_at IS NULL` for that ambulance.
6. **Live UI & Persistence Verification:** Launch JavaFX application, verify login/dashboards across all 5 roles via screenshots, restart/re-query DB to confirm persistence, and run backup + restore test.
