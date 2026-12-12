package com.emergency.support;

import com.emergency.config.DatabaseConfig;
import com.emergency.config.EmbeddedDatabaseManager;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Shared isolated embedded MariaDB instance for JUnit test suites (zero XAMPP dependency).
 */
public final class TestDatabaseSupport {

    private static EmbeddedDatabaseManager manager;
    private static DatabaseConfig externalViewConfig;

    private TestDatabaseSupport() {
    }

    public static synchronized DatabaseConfig testConfig() {
        if (externalViewConfig == null) {
            Path testDataDir = Paths.get("target", "test-mariadb-data");
            Path testBinDir = Paths.get("target", "test-mariadb-bin");
            DatabaseConfig bootCfg = DatabaseConfig.embeddedAt(testDataDir, testBinDir, true);
            manager = EmbeddedDatabaseManager.startIfNeeded(bootCfg);
            DatabaseConfig resolved = manager.getResolvedConfig();
            externalViewConfig = DatabaseConfig.external(
                    resolved.url(), resolved.username(), resolved.password());
        }
        return externalViewConfig;
    }
}
