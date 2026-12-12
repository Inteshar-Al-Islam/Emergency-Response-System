# Emergency Response & Ambulance Dispatch Management System
**Dhaka Control Center (Dhaka Metro · Mirpur · Savar)**

Desktop application built with Core Java (`--release 21`), JavaFX 25 + FXML + CSS, JDBC, MariaDB/MySQL InnoDB, Maven Wrapper, and JUnit 5.

## Quick Start (VS Code & Zero-XAMPP Embedded Database)

No XAMPP or manual MySQL setup is required. On first run, the application automatically starts a local embedded MariaDB engine under `./data/mariadb`, creates `ers_control_center`, applies [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql), [indexes.sql](file:///d:/ERS/backend/database/sql/indexes.sql), [sample-data.sql](file:///d:/ERS/backend/database/sql/sample-data.sql), and [seed-road-network.sql](file:///d:/ERS/backend/database/sql/seed-road-network.sql), and persists all changes across restarts.

### Project Structure ("Where Is What")
- **`frontend/`** — JavaFX Presentation Layer
  - `frontend/java/com/emergency/`: [Main.java](file:///d:/ERS/frontend/java/com/emergency/Main.java), [EmergencyApp.java](file:///d:/ERS/frontend/java/com/emergency/EmergencyApp.java), `util/` (`AsyncTaskRunner`, `DateTimeUtil`)
  - `frontend/java/com/emergency/controller/`:
    - `auth/` — `LoginController`, `RegisterController`
    - `dashboard/` — `PublicDashboardController`, `OperatorDashboardController`, `DispatcherDashboardController`, `PersonnelDashboardController`, `AdminDashboardController`, `RoleViewController`
    - `common/` — `MainShellController`, `SceneNavigator`, `UiHelpers`
  - `frontend/resources/`: `css/app.css`, `fxml/auth/`, `fxml/dashboard/`, `fxml/shell/`
- **`backend/`** — Domain Logic, JDBC Persistence, Tests & Database
  - `backend/java/com/emergency/config/` — `AppContext`, `DatabaseConfig`, `EmbeddedDatabaseManager`, `JdbcConnectionProvider`, `TransactionManager`, `SqlScriptRunner`
  - `backend/java/com/emergency/model/` — `entity/` (18 domain classes) & `enums/` (19 enums)
  - `backend/java/com/emergency/dao/` — `common/`, `auth/`, `intake/`, `dispatch/`, `routing/`, `governance/`
  - `backend/java/com/emergency/service/` — `auth/`, `intake/`, `dispatch/`, `routing/` (`DijkstraRouter`, `RouteOptimizationService`), `governance/`
  - `backend/java/com/emergency/security/` · `validation/` · `exception/` · `util/CaseCodeGenerator`
  - `backend/database/` — `sql/` (DDL, indexes, seeds), `scripts/` (`backup.ps1`, `restore.ps1`), `backups/`
  - `backend/test/java/` — JUnit 5 unit & integration suites

### Run in VS Code
1. Open folder `d:/ERS` in VS Code (wait a few seconds for *Extension Pack for Java* to finish importing [pom.xml](file:///d:/ERS/pom.xml)).
2. Press **F5** (or **Run → Run Without Debugging**, or click **Run** above `main` in [Main.java](file:///d:/ERS/frontend/java/com/emergency/Main.java), or click the **▷ Run Code** button).
3. Or run via **Terminal → Run Task → Run Emergency Response System (Maven javafx:run)**.

### Run from Terminal
- **Git Bash:**
  ```bash
  ./mvnw test
  ./mvnw javafx:run
  ```
- **PowerShell / CMD:**
  ```powershell
  .\mvnw.cmd test
  .\mvnw.cmd javafx:run
  ```

### Optional: External MySQL / MariaDB Server
To connect to an external database instead of the automatic embedded database, copy [db.properties.example](file:///d:/ERS/backend/resources/config/db.properties.example) to `config/db.properties` (excluded from Git) or set `ERS_DB_URL`, `ERS_DB_USER`, and `ERS_DB_PASSWORD`.

## Academic Demonstration Accounts (`sample-data.sql`)
All seeded accounts use password **`bubt1234`**:
- **Admin:** `admin@ers.dhaka` / `bubt1234`
- **Dispatcher:** `dispatcher@ers.dhaka` / `bubt1234`
- **Call Operator:** `operator@ers.dhaka` / `bubt1234`
- **Ambulance Personnel:** `crew1@ers.dhaka` (standby) or `crew2@ers.dhaka` (active en route) / `bubt1234`
- **Public Users:** `tanvir@citizen.dhaka` (Green), `nusrat@citizen.dhaka` (Red warning), `farhan@citizen.dhaka` (Suspended) / `bubt1234`

## Documentation
- [Requirements](file:///d:/ERS/docs/requirements.md)
- [Architecture](file:///d:/ERS/docs/architecture.md)
- [Database Design](file:///d:/ERS/docs/database-design.md)
- [Workflows & State Machines](file:///d:/ERS/docs/workflows.md)
- [UI Specification](file:///d:/ERS/docs/ui-specification.md)
- [Security](file:///d:/ERS/docs/security.md)
- [Test Plan](file:///d:/ERS/docs/test-plan.md)
- [Deployment & Backup](file:///d:/ERS/docs/deployment.md)
- [Architectural Decisions](file:///d:/ERS/docs/decisions.md)
