package com.emergency.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC ConnectionProvider backed by DriverManager with explicit timeouts.
 */
public class JdbcConnectionProvider implements ConnectionProvider {

    private final DatabaseConfig config;

    public JdbcConnectionProvider(DatabaseConfig config) {
        this.config = config;
    }

    @Override
    public Connection getConnection() throws SQLException {
        DriverManager.setLoginTimeout(5);
        return DriverManager.getConnection(config.url(), config.username(), config.password());
    }
}
