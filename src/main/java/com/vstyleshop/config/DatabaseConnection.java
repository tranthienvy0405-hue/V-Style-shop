package com.vstyleshop.config;

import com.microsoft.sqlserver.jdbc.SQLServerConnectionPoolDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.sql.ConnectionEvent;
import javax.sql.ConnectionEventListener;
import javax.sql.PooledConnection;

/** Cổng tạo kết nối JDBC tập trung sử dụng pool kết nối ấm của mssql-jdbc để tránh mở/đóng TCP liên tục. */
public final class DatabaseConnection {
    private static final int MAX_IDLE_CONNECTIONS = 4;

    private static DbConfig activeConfig = DbConfig.loadDefault();
    private static SQLServerConnectionPoolDataSource dataSource = buildDataSource(activeConfig);
    private static final Deque<PooledConnection> IDLE_POOL = new ArrayDeque<>();

    private DatabaseConnection() {
    }

    public static synchronized void setConfig(DbConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("DbConfig khong duoc null");
        }
        closePool();
        activeConfig = config;
        dataSource = buildDataSource(config);
    }

    public static synchronized void resetDefault() {
        setConfig(DbConfig.loadDefault());
    }

    public static synchronized DbConfig getConfig() {
        return activeConfig;
    }

    /** Mượn một kết nối logic từ pool; gọi close() trên Connection sẽ trả kết nối về pool để tái sử dụng. */
    public static Connection getConnection() throws SQLException {
        while (true) {
            PooledConnection pc = popIdleOrNull();
            boolean fromPool = pc != null;
            if (!fromPool) {
                pc = createPooledConnection();
            }
            try {
                Connection logical = pc.getConnection();
                if (!logical.isValid(2)) {
                    quietClose(pc);
                    if (!fromPool) {
                        throw new SQLException("Ket noi JDBC vua tao khong hop le.");
                    }
                    continue;
                }
                if (!logical.getAutoCommit()) {
                    logical.rollback();
                    logical.setAutoCommit(true);
                }
                return logical;
            } catch (SQLException e) {
                quietClose(pc);
                if (!fromPool) {
                    throw e;
                }
            }
        }
    }

    public static synchronized void closePool() {
        while (!IDLE_POOL.isEmpty()) {
            quietClose(IDLE_POOL.pollFirst());
        }
    }

    private static synchronized PooledConnection popIdleOrNull() {
        return IDLE_POOL.pollFirst();
    }

    private static PooledConnection createPooledConnection() throws SQLException {
        SQLServerConnectionPoolDataSource ds;
        synchronized (DatabaseConnection.class) {
            ds = dataSource;
        }
        PooledConnection pc = ds.getPooledConnection();
        pc.addConnectionEventListener(new ConnectionEventListener() {
            @Override
            public void connectionClosed(ConnectionEvent event) {
                returnToPool(pc);
            }

            @Override
            public void connectionErrorOccurred(ConnectionEvent event) {
                discardFromPool(pc);
            }
        });
        return pc;
    }

    private static synchronized void returnToPool(PooledConnection pc) {
        if (IDLE_POOL.size() >= MAX_IDLE_CONNECTIONS) {
            quietClose(pc);
            return;
        }
        if (!IDLE_POOL.contains(pc)) {
            IDLE_POOL.offerFirst(pc);
        }
    }

    private static synchronized void discardFromPool(PooledConnection pc) {
        IDLE_POOL.remove(pc);
        quietClose(pc);
    }

    private static SQLServerConnectionPoolDataSource buildDataSource(DbConfig cfg) {
        SQLServerConnectionPoolDataSource ds = new SQLServerConnectionPoolDataSource();
        ds.setServerName(cfg.getHost());
        ds.setPortNumber(Integer.parseInt(cfg.getPort()));
        ds.setDatabaseName(cfg.getDbName());
        ds.setUser(cfg.getUser());
        ds.setPassword(cfg.getPassword());
        ds.setEncrypt(String.valueOf(cfg.isEncrypt()));
        ds.setTrustServerCertificate(cfg.isTrustServerCertificate());
        ds.setLoginTimeout(30);
        ds.setSocketTimeout(30000);
        return ds;
    }

    private static void quietClose(PooledConnection pc) {
        if (pc != null) {
            try {
                pc.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
