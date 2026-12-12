package com.emergency.config;

import ch.vorburger.exec.ManagedProcessException;
import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Manages the self-contained embedded MariaDB server lifecycle, first-boot schema/seed
 * provisioning, abrupt-stop recovery, and graceful shutdown so the application runs without XAMPP.
 */
public final class EmbeddedDatabaseManager implements AutoCloseable {

    private final DB embeddedDb;
    private final DatabaseConfig resolvedConfig;
    private final Path metaFile;
    private volatile boolean stopped;

    private EmbeddedDatabaseManager(DB embeddedDb, DatabaseConfig resolvedConfig, Path metaFile) {
        this.embeddedDb = embeddedDb;
        this.resolvedConfig = resolvedConfig;
        this.metaFile = metaFile;
    }

    public static EmbeddedDatabaseManager startIfNeeded(DatabaseConfig config) {
        if (!config.embedded()) {
            return new EmbeddedDatabaseManager(null, config, null);
        }

        try {
            if (!config.deleteOnShutdown()) {
                String tmpPrefix = System.getProperty("java.io.tmpdir");
                if (tmpPrefix != null
                        && normalizePath(config.dataDir()).startsWith(tmpPrefix.toLowerCase(Locale.ROOT))) {
                    throw new IllegalArgumentException(
                            "Persistent embedded data directory must not reside inside system temp dir: "
                            + config.dataDir());
                }
            }

            Files.createDirectories(config.dataDir());
            Files.createDirectories(config.baseDir());
            Path metaFile = config.dataDir().resolve(".ers-embedded.meta");
            cleanupOrphanedInstanceIfPresent(metaFile, config);

            DBConfigurationBuilder builder = DBConfigurationBuilder.newBuilder();
            builder.setPort(0); // Ephemeral free localhost port; never conflicts with port 3306.
            builder.setDataDir(config.dataDir().toFile());
            builder.setBaseDir(config.baseDir().toFile());
            builder.setDeletingTemporaryBaseAndDataDirsOnShutdown(config.deleteOnShutdown());
            builder.addArg("--bind-address=127.0.0.1");
            builder.addArg("--character-set-server=utf8mb4");
            builder.addArg("--collation-server=utf8mb4_unicode_ci");

            DB db = DB.newEmbeddedDB(builder.build());
            db.start();

            int port = db.getConfiguration().getPort();
            recordRuntimeMetadata(metaFile, port, config.dataDir());

            String rootServerUrl = "jdbc:mariadb://127.0.0.1:" + port + "/";
            String dbUrl = "jdbc:mariadb://127.0.0.1:" + port + "/" + config.databaseName();

            bootstrapSchemaAndSeed(rootServerUrl, dbUrl, config);

            EmbeddedDatabaseManager manager = new EmbeddedDatabaseManager(
                    db, config.withResolvedUrl(dbUrl), metaFile);
            Runtime.getRuntime().addShutdownHook(new Thread(manager::close, "ers-embedded-db-shutdown"));
            return manager;
        } catch (SQLException | IOException ex) {
            throw new IllegalStateException("Failed to start embedded MariaDB database: " + ex.getMessage(), ex);
        }
    }

    private static void cleanupOrphanedInstanceIfPresent(Path metaFile, DatabaseConfig config) {
        Integer oldPort = null;
        Long oldPid = null;

        if (Files.isRegularFile(metaFile)) {
            try {
                List<String> lines = Files.readAllLines(metaFile, StandardCharsets.UTF_8);
                if (!lines.isEmpty()) {
                    oldPort = Integer.parseInt(lines.get(0).trim());
                }
                if (lines.size() >= 2) {
                    oldPid = Long.parseLong(lines.get(1).trim());
                }
            } catch (Exception ignored) {
                // Continue with process-scan fallback.
            }
        }

        String normalizedDataDir = normalizePath(config.dataDir());
        List<ProcessHandle> matchingOrphans = ProcessHandle.allProcesses()
                .filter(ProcessHandle::isAlive)
                .filter(p -> matchesEmbeddedMysqld(p, normalizedDataDir))
                .toList();

        if (!matchingOrphans.isEmpty() || (oldPid != null && oldPid > 0)) {
            if (oldPort != null && oldPort > 0) {
                String oldUrl = "jdbc:mariadb://127.0.0.1:" + oldPort + "/";
                try (Connection conn = DriverManager.getConnection(oldUrl, config.username(), config.password());
                     Statement stmt = conn.createStatement()) {
                    stmt.execute("SHUTDOWN");
                } catch (SQLException ignored) {
                    // Fall back to process termination below.
                }
            }

            for (ProcessHandle orphan : matchingOrphans) {
                waitOrTerminate(orphan, 4000);
            }
            if (oldPid != null && oldPid > 0) {
                Optional<ProcessHandle> byPid = ProcessHandle.of(oldPid);
                if (byPid.isPresent() && byPid.get().isAlive()
                        && matchesEmbeddedMysqld(byPid.get(), normalizedDataDir)) {
                    waitOrTerminate(byPid.get(), 4000);
                }
            }
        }

        try {
            Files.deleteIfExists(metaFile);
        } catch (IOException ignored) {
            // Best-effort cleanup.
        }
    }

    private static boolean matchesEmbeddedMysqld(ProcessHandle handle, String normalizedDataDir) {
        ProcessHandle.Info info = handle.info();
        String cmdLine = info.commandLine().orElse("");
        String cmdExec = info.command().orElse("");
        String joinedArgs = info.arguments().map(arr -> String.join(" ", Arrays.asList(arr))).orElse("");
        String combined = (cmdLine + " " + cmdExec + " " + joinedArgs).toLowerCase(Locale.ROOT);
        return combined.contains("mysqld") && combined.contains(normalizedDataDir);
    }

    private static String normalizePath(Path path) {
        try {
            return path.toRealPath().toString().toLowerCase(Locale.ROOT);
        } catch (IOException ex) {
            return path.toAbsolutePath().normalize().toString().toLowerCase(Locale.ROOT);
        }
    }

    private static void recordRuntimeMetadata(Path metaFile, int port, Path dataDir) {
        try {
            String normalizedDataDir = normalizePath(dataDir);
            long mysqldPid = ProcessHandle.allProcesses()
                    .filter(ProcessHandle::isAlive)
                    .filter(p -> matchesEmbeddedMysqld(p, normalizedDataDir))
                    .map(ProcessHandle::pid)
                    .findFirst()
                    .orElse(-1L);
            Files.writeString(metaFile, port + "\n" + mysqldPid + "\n", StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Non-fatal metadata write.
        }
    }

    private static void waitOrTerminate(ProcessHandle handle, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (handle.isAlive() && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        if (handle.isAlive()) {
            handle.destroy();
            long forceDeadline = System.currentTimeMillis() + 2000;
            while (handle.isAlive() && System.currentTimeMillis() < forceDeadline) {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            if (handle.isAlive()) {
                handle.destroyForcibly();
            }
        }
    }

    private static void bootstrapSchemaAndSeed(String rootServerUrl, String dbUrl, DatabaseConfig config)
            throws SQLException, IOException {
        try (Connection rootConn = DriverManager.getConnection(rootServerUrl, config.username(), config.password());
             Statement stmt = rootConn.createStatement()) {
            stmt.execute("CREATE DATABASE IF NOT EXISTS `" + config.databaseName()
                    + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }

        try (Connection dbConn = DriverManager.getConnection(dbUrl, config.username(), config.password())) {
            Path dbFolder = Paths.get("backend", "database", "sql");
            boolean schemaAlreadyExists = tableExists(dbConn, config.databaseName(), "roles");
            if (!schemaAlreadyExists) {
                SqlScriptRunner.executeClasspathOrFile(dbConn, "/database/schema.sql", dbFolder.resolve("schema.sql"));
                SqlScriptRunner.executeClasspathOrFile(dbConn, "/database/indexes.sql", dbFolder.resolve("indexes.sql"));
                SqlScriptRunner.executeClasspathOrFile(dbConn, "/database/sample-data.sql", dbFolder.resolve("sample-data.sql"));
                SqlScriptRunner.executeClasspathOrFile(
                        dbConn, "/database/seed-road-network.sql", dbFolder.resolve("seed-road-network.sql"));
            } else if (!tableExists(dbConn, config.databaseName(), "road_nodes")) {
                upgradeLegacyRoutingSchema(dbConn, config.databaseName(), dbFolder);
            }
            if (!tableExists(dbConn, config.databaseName(), "user_preferences")) {
                ensureUserPreferencesTable(dbConn);
            }
            if (schemaAlreadyExists) {
                syncSeedAccountsAndContacts(dbConn);
            }
        }
    }

    private static void syncSeedAccountsAndContacts(Connection conn) throws SQLException {
        String[][] userMigrations = {
                {"admin@ers.dhaka",       "shaharia@gmail.com",    "Shaharia"},
                {"dispatcher@ers.dhaka",  "inteshar@gmail.com",    "Inteshar"},
                {"dispatcher2@ers.dhaka", "dispatcher2@gmail.com", null},
                {"operator@ers.dhaka",    "biplob@gmail.com",      "Biplob"},
                {"crew1@ers.dhaka",       "fahad@gmail.com",       "Fahad"},
                {"crew2@ers.dhaka",       "crew2@gmail.com",       null},
                {"crew3@ers.dhaka",       "crew3@gmail.com",       null},
                {"tanvir@citizen.dhaka",  "tanvir@gmail.com",      null},
                {"nusrat@citizen.dhaka",  "nusrat@gmail.com",      null},
                {"farhan@citizen.dhaka",  "farhan@gmail.com",      null},
                {"sabina@citizen.dhaka",  "sabina@gmail.com",      null}
        };
        for (String[] m : userMigrations) {
            try (PreparedStatement check = conn.prepareStatement("SELECT COUNT(*) FROM users WHERE email = ?")) {
                check.setString(1, m[1]);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        continue;
                    }
                }
            }
            if (m[2] != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE users SET full_name = ?, email = ? WHERE email = ?")) {
                    ps.setString(1, m[2]);
                    ps.setString(2, m[1]);
                    ps.setString(3, m[0]);
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET email = ? WHERE email = ?")) {
                    ps.setString(1, m[1]);
                    ps.setString(2, m[0]);
                    ps.executeUpdate();
                }
            }
        }
        String[][] hospitalPhones = {
                {"1", "01711551650", "02-55165088"},
                {"2", "01713814440", "02-8144400"},
                {"3", "01711580547", "02-58054708"},
                {"4", "01711913080", "02-9130800"},
                {"5", "01716358146", "01716-358146"}
        };
        for (String[] hp : hospitalPhones) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE hospitals SET contact_number = ? WHERE hospital_id = ? AND contact_number = ?")) {
                ps.setString(1, hp[1]);
                ps.setLong(2, Long.parseLong(hp[0]));
                ps.setString(3, hp[2]);
                ps.executeUpdate();
            }
        }
    }

    private static void ensureUserPreferencesTable(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS user_preferences (
                        user_id BIGINT PRIMARY KEY,
                        theme_name ENUM('SOFT_TEAL', 'DEEP_OCEAN', 'SAGE_MIST') NOT NULL DEFAULT 'SOFT_TEAL',
                        sidebar_collapsed BOOLEAN NOT NULL DEFAULT FALSE,
                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        CONSTRAINT fk_user_prefs_user FOREIGN KEY (user_id) REFERENCES users (user_id)
                            ON UPDATE RESTRICT ON DELETE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                    """);
        }
    }

    private static void upgradeLegacyRoutingSchema(Connection conn, String schemaName, Path dbFolder)
            throws SQLException, IOException {
        SqlScriptRunner.executeClasspathOrFile(conn, "/database/schema.sql", dbFolder.resolve("schema.sql"));
        try (Statement stmt = conn.createStatement()) {
            if (!columnExists(conn, schemaName, "ambulances", "base_node_id")) {
                stmt.execute("ALTER TABLE ambulances ADD COLUMN base_node_id BIGINT NULL AFTER assigned_personnel_id");
                stmt.execute("""
                        ALTER TABLE ambulances ADD CONSTRAINT fk_ambulances_base_node
                        FOREIGN KEY (base_node_id) REFERENCES road_nodes (node_id)
                        ON UPDATE RESTRICT ON DELETE SET NULL
                        """);
                stmt.execute("CREATE INDEX idx_ambulances_base_node ON ambulances (base_node_id)");
            }
            if (!columnExists(conn, schemaName, "emergency_cases", "nearest_node_id")) {
                stmt.execute("ALTER TABLE emergency_cases ADD COLUMN nearest_node_id BIGINT NULL AFTER landmark");
                stmt.execute("""
                        ALTER TABLE emergency_cases ADD CONSTRAINT fk_cases_nearest_node
                        FOREIGN KEY (nearest_node_id) REFERENCES road_nodes (node_id)
                        ON UPDATE RESTRICT ON DELETE SET NULL
                        """);
                stmt.execute("CREATE INDEX idx_cases_nearest_node ON emergency_cases (nearest_node_id)");
            }
            createIndexIfMissing(conn, stmt, schemaName, "road_nodes", "idx_road_nodes_zone_type",
                    "CREATE INDEX idx_road_nodes_zone_type ON road_nodes (operational_zone, node_type)");
            createIndexIfMissing(conn, stmt, schemaName, "road_nodes", "idx_road_nodes_hospital",
                    "CREATE INDEX idx_road_nodes_hospital ON road_nodes (hospital_id)");
            createIndexIfMissing(conn, stmt, schemaName, "road_edges", "idx_road_edges_from",
                    "CREATE INDEX idx_road_edges_from ON road_edges (from_node_id, traffic_status)");
            createIndexIfMissing(conn, stmt, schemaName, "road_edges", "idx_road_edges_to",
                    "CREATE INDEX idx_road_edges_to ON road_edges (to_node_id, traffic_status)");
            createIndexIfMissing(conn, stmt, schemaName, "dispatch_route_steps", "idx_route_steps_node",
                    "CREATE INDEX idx_route_steps_node ON dispatch_route_steps (node_id)");
        }
        SqlScriptRunner.executeClasspathOrFile(
                conn, "/database/seed-road-network.sql", dbFolder.resolve("seed-road-network.sql"));
    }

    private static void createIndexIfMissing(
            Connection conn, Statement stmt, String schemaName, String tableName, String indexName, String ddl)
            throws SQLException {
        if (!indexExists(conn, schemaName, tableName, indexName)) {
            stmt.execute(ddl);
        }
    }

    private static boolean columnExists(Connection conn, String schemaName, String tableName, String columnName)
            throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = ? AND table_name = ? AND column_name = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, schemaName);
            ps.setString(2, tableName);
            ps.setString(3, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static boolean indexExists(Connection conn, String schemaName, String tableName, String indexName)
            throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM information_schema.statistics
                WHERE table_schema = ? AND table_name = ? AND index_name = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, schemaName);
            ps.setString(2, tableName);
            ps.setString(3, indexName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static boolean tableExists(Connection conn, String schemaName, String tableName) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = ? AND table_name = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, schemaName);
            ps.setString(2, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public DatabaseConfig getResolvedConfig() {
        return resolvedConfig;
    }

    @Override
    public synchronized void close() {
        if (stopped || embeddedDb == null) {
            return;
        }
        stopped = true;
        try (Connection conn = DriverManager.getConnection(
                resolvedConfig.url(), resolvedConfig.username(), resolvedConfig.password());
             Statement stmt = conn.createStatement()) {
            stmt.execute("SHUTDOWN");
        } catch (SQLException ignored) {
            // Fall through to managed process stop if server already halted.
        }
        try {
            embeddedDb.stop();
        } catch (ManagedProcessException ignored) {
            // Process already stopped or shutting down.
        }
        if (metaFile != null) {
            try {
                Files.deleteIfExists(metaFile);
            } catch (IOException ignored) {
                // Ignore cleanup error on shutdown.
            }
        }
    }
}
