package com.vstyleshop.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Cấu hình kết nối JDBC tới SQL Server, ưu tiên system property / env rồi đến db.properties. */
public class DbConfig {
    private final String host;
    private final String port;
    private final String dbName;
    private final String user;
    private final String password;
    private final boolean encrypt;
    private final boolean trustServerCertificate;

    public DbConfig(String host, String port, String dbName, String user, String password,
                    boolean encrypt, boolean trustServerCertificate) {
        this.host = host;
        this.port = port;
        this.dbName = dbName;
        this.user = user;
        this.password = password;
        this.encrypt = encrypt;
        this.trustServerCertificate = trustServerCertificate;
    }

    /** Nạp cấu hình mặc định từ db.properties cục bộ (có ghi đè qua system properties hoặc env). */
    public static DbConfig loadDefault() {
        Properties props = new Properties();
        String explicitPath = System.getProperty("vstyle.db.config", "db.properties");
        Path path = Path.of(explicitPath);
        if (!Files.exists(path) && Files.exists(Path.of("db.properties.example"))) {
            path = Path.of("db.properties.example");
        }
        if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Khong the doc file cau hinh CSDL: " + path.toAbsolutePath(), e);
            }
        }

        String host = resolve("vstyle.db.host", "VSTYLE_DB_HOST", props.getProperty("db.host", "127.0.0.1"));
        String port = resolve("vstyle.db.port", "VSTYLE_DB_PORT", props.getProperty("db.port", "1433"));
        String dbName = resolve("vstyle.db.name", "VSTYLE_DB_NAME", props.getProperty("db.name", "VStyleShop"));
        String user = resolve("vstyle.db.user", "VSTYLE_DB_USER", props.getProperty("db.user", "vstyle_app"));
        String password = resolve("vstyle.db.password", "VSTYLE_DB_PASSWORD", props.getProperty("db.password", "VStyle@2026"));
        boolean encrypt = Boolean.parseBoolean(resolve("vstyle.db.encrypt", "VSTYLE_DB_ENCRYPT", props.getProperty("db.encrypt", "false")));
        boolean trust = Boolean.parseBoolean(resolve("vstyle.db.trustServerCertificate", "VSTYLE_DB_TRUST_CERT", props.getProperty("db.trustServerCertificate", "true")));
        return new DbConfig(host, port, dbName, user, password, encrypt, trust);
    }

    private static String resolve(String sysProp, String envVar, String fallback) {
        String val = System.getProperty(sysProp);
        if (val != null && !val.isBlank()) {
            return val.trim();
        }
        val = System.getenv(envVar);
        if (val != null && !val.isBlank()) {
            return val.trim();
        }
        return fallback != null ? fallback.trim() : "";
    }

    public String getHost() { return host; }
    public String getPort() { return port; }
    public String getDbName() { return dbName; }
    public String getUser() { return user; }
    public String getPassword() { return password; }
    public boolean isEncrypt() { return encrypt; }
    public boolean isTrustServerCertificate() { return trustServerCertificate; }

    public String getJdbcUrl() {
        return "jdbc:sqlserver://" + host + ":" + port
                + ";databaseName=" + dbName
                + ";encrypt=" + encrypt
                + ";trustServerCertificate=" + trustServerCertificate
                + ";loginTimeout=30;socketTimeout=30000;";
    }
}
