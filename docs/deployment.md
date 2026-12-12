# Deployment, Configuration & Backup Guide

## 1. Prerequisites
- **Java:** JDK 25 (`javac`/`java` on `PATH`; targets `--release 21` with JavaFX 25)
- **Database:** Self-contained **embedded MariaDB (`MariaDB4j 3.3.1` + `11.4.5` InnoDB)** managed automatically by the application — **zero XAMPP or manual DB installation required**.
- **IDE / Build:** VS Code (with Extension Pack for Java + `.vscode/launch.json`) or included Maven Wrapper (`mvnw.cmd` / `./mvnw`).

## 2. Automatic Database Initialization (Default Mode)
1. On launch, `EmbeddedDatabaseManager` starts a localhost (`127.0.0.1`) MariaDB instance on a free ephemeral port using `./data/mariadb`.
2. If `ers_control_center` has not yet been initialized, `SqlScriptRunner` automatically applies [schema.sql](file:///d:/ERS/backend/database/sql/schema.sql), [indexes.sql](file:///d:/ERS/backend/database/sql/indexes.sql), [sample-data.sql](file:///d:/ERS/backend/database/sql/sample-data.sql), and [seed-road-network.sql](file:///d:/ERS/backend/database/sql/seed-road-network.sql).
3. On subsequent launches, existing data under `./data/mariadb` is preserved and reopened without re-seeding.
4. When the application window closes, `EmergencyApp.stop()` shuts down the embedded database cleanly.

## 3. Optional External Database Configuration (No Credentials in Git)
If connecting to an external MySQL 8.0 or MariaDB server instead of embedded mode, copy [db.properties.example](file:///d:/ERS/backend/resources/config/db.properties.example) to `config/db.properties` (outside source control) or set environment variables:
- `ERS_DB_MODE=external`
- `ERS_DB_URL` (e.g. `jdbc:mariadb://127.0.0.1:3306/ers_control_center`)
- `ERS_DB_USER`
- `ERS_DB_PASSWORD`

## 4. Build, Test & Run
```powershell
.\mvnw.cmd test
.\mvnw.cmd javafx:run
```

## 5. Backup & Restoration
- Create backup: `powershell -ExecutionPolicy Bypass -File .\backend\database\scripts\backup.ps1`
- Restore backup: `powershell -ExecutionPolicy Bypass -File .\backend\database\scripts\restore.ps1 -BackupFile .\backend\database\backups\<file>.sql`
Always verify restoration on a fresh or test run before final demonstration.
