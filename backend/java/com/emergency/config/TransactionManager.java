package com.emergency.config;

import com.emergency.exception.AppException;
import com.emergency.exception.DataAccessException;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Coordinates atomic JDBC transactions with explicit rollback and connection cleanup.
 */
public class TransactionManager {

    private final ConnectionProvider connectionProvider;

    public TransactionManager(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlVoidWork {
        void execute(Connection connection) throws SQLException;
    }

    public <T> T inTransaction(SqlWork<T> work) {
        try (Connection conn = connectionProvider.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.execute(conn);
                conn.commit();
                return result;
            } catch (AppException ex) {
                rollbackQuietly(conn);
                throw ex;
            } catch (SQLException ex) {
                rollbackQuietly(conn);
                throw new DataAccessException("Database transaction failed.", ex);
            } catch (RuntimeException ex) {
                rollbackQuietly(conn);
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Connection is closing via try-with-resources.
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Unable to connect to the database.", ex);
        }
    }

    public void inTransactionVoid(SqlVoidWork work) {
        inTransaction(conn -> {
            work.execute(conn);
            return null;
        });
    }

    public <T> T inReadOnly(SqlWork<T> work) {
        try (Connection conn = connectionProvider.getConnection()) {
            return work.execute(conn);
        } catch (SQLException ex) {
            throw new DataAccessException("Database query failed.", ex);
        }
    }

    private void rollbackQuietly(Connection conn) {
        try {
            if (!conn.isClosed()) {
                conn.rollback();
            }
        } catch (SQLException ignored) {
            // Preserve original exception.
        }
    }
}
