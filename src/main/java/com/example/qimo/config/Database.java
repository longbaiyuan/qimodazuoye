package com.example.qimo.config;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * JavaEE8 基线数据库连接：MySQL 8 + 原生 JDBC。
 * 配置优先级：JVM 系统属性 tax.db.* > 环境变量 TAX_DB_* > classpath:db.properties > 内置默认值。
 * 密码不写入源码，便于 Docker / 云服务器外置注入（实验七部署加固项）。
 */
public final class Database {

    private static volatile boolean initialized = false;
    private static final Properties CONFIG = new Properties();

    static {
        try (InputStream in = Database.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                CONFIG.load(in);
            }
        } catch (Exception ignored) {
            // 允许只通过环境变量配置
        }
    }

    private Database() {
    }

    private static String setting(String key, String envKey, String defaultValue) {
        String value = System.getProperty("tax.db." + key);
        if (value == null || value.trim().isEmpty()) {
            value = System.getenv(envKey);
        }
        if (value == null || value.trim().isEmpty()) {
            value = CONFIG.getProperty(key);
        }
        if (value == null || value.trim().isEmpty()) {
            value = defaultValue;
        }
        return value.trim();
    }

    public static String url() {
        return setting("url", "TAX_DB_URL",
                "jdbc:mysql://127.0.0.1:3307/taxdb?useUnicode=true&characterEncoding=utf8"
                        + "&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true");
    }

    public static String user() {
        return setting("user", "TAX_DB_USER", "root");
    }

    public static String password() {
        return setting("password", "TAX_DB_PASSWORD", "");
    }

    public static Connection getConnection() throws SQLException {
        ensureInitialized();
        return DriverManager.getConnection(url(), user(), password());
    }

    public static synchronized void ensureInitialized() {
        if (initialized) {
            return;
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection connection = DriverManager.getConnection(url(), user(), password())) {
                createSchema(connection);
                SeedData.seed(connection);
            }
            initialized = true;
        } catch (Exception e) {
            throw new IllegalStateException("数据库初始化失败: " + e.getMessage(), e);
        }
    }

    private static void createSchema(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS sys_user (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "username VARCHAR(64) NOT NULL UNIQUE," +
                    "password VARCHAR(128) NOT NULL," +
                    "display_name VARCHAR(64) NOT NULL," +
                    "user_role VARCHAR(20) NOT NULL," +
                    "taxpayer_id BIGINT," +
                    "status VARCHAR(20) NOT NULL," +
                    "created_at VARCHAR(32) NOT NULL" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            statement.execute("CREATE TABLE IF NOT EXISTS taxpayer (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "taxpayer_no VARCHAR(32) NOT NULL UNIQUE," +
                    "name VARCHAR(128) NOT NULL," +
                    "taxpayer_type VARCHAR(32) NOT NULL," +
                    "legal_person VARCHAR(64)," +
                    "id_card VARCHAR(32)," +
                    "phone VARCHAR(32)," +
                    "email VARCHAR(128)," +
                    "address VARCHAR(255)," +
                    "industry VARCHAR(64)," +
                    "registration_date VARCHAR(16)," +
                    "tax_office VARCHAR(64)," +
                    "status VARCHAR(20) NOT NULL," +
                    "created_at VARCHAR(32) NOT NULL," +
                    "updated_at VARCHAR(32)," +
                    "INDEX idx_taxpayer_no (taxpayer_no)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            statement.execute("CREATE TABLE IF NOT EXISTS tax_type (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "code VARCHAR(32) NOT NULL UNIQUE," +
                    "name VARCHAR(64) NOT NULL," +
                    "rate DECIMAL(10,4) NOT NULL," +
                    "description VARCHAR(255)," +
                    "status VARCHAR(20) NOT NULL," +
                    "created_at VARCHAR(32) NOT NULL" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            statement.execute("CREATE TABLE IF NOT EXISTS tax_declaration (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "declaration_no VARCHAR(40) NOT NULL UNIQUE," +
                    "taxpayer_id BIGINT NOT NULL," +
                    "tax_type_id BIGINT NOT NULL," +
                    "period_start VARCHAR(16) NOT NULL," +
                    "period_end VARCHAR(16) NOT NULL," +
                    "taxable_amount DECIMAL(18,2) NOT NULL," +
                    "tax_rate DECIMAL(10,4) NOT NULL," +
                    "tax_amount DECIMAL(18,2) NOT NULL," +
                    "paid_amount DECIMAL(18,2) NOT NULL DEFAULT 0," +
                    "status VARCHAR(20) NOT NULL," +
                    "submit_time VARCHAR(32)," +
                    "reviewer VARCHAR(64)," +
                    "review_time VARCHAR(32)," +
                    "review_comment VARCHAR(500)," +
                    "created_at VARCHAR(32) NOT NULL," +
                    "updated_at VARCHAR(32)," +
                    "INDEX idx_declaration_taxpayer (taxpayer_id)," +
                    "INDEX idx_declaration_status (status)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            statement.execute("CREATE TABLE IF NOT EXISTS audit_record (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "declaration_id BIGINT NOT NULL," +
                    "declaration_no VARCHAR(40) NOT NULL," +
                    "action VARCHAR(32) NOT NULL," +
                    "comment VARCHAR(500)," +
                    "auditor VARCHAR(64)," +
                    "created_at VARCHAR(32) NOT NULL," +
                    "INDEX idx_audit_declaration (declaration_id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            statement.execute("CREATE TABLE IF NOT EXISTS payment (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "payment_no VARCHAR(40) NOT NULL UNIQUE," +
                    "declaration_id BIGINT NOT NULL," +
                    "amount DECIMAL(18,2) NOT NULL," +
                    "method VARCHAR(32) NOT NULL," +
                    "payment_date VARCHAR(32) NOT NULL," +
                    "status VARCHAR(20) NOT NULL," +
                    "operator VARCHAR(64)," +
                    "created_at VARCHAR(32) NOT NULL," +
                    "INDEX idx_payment_declaration (declaration_id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            statement.execute("CREATE TABLE IF NOT EXISTS invoice (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "invoice_no VARCHAR(40) NOT NULL UNIQUE," +
                    "taxpayer_id BIGINT NOT NULL," +
                    "invoice_type VARCHAR(32) NOT NULL," +
                    "amount DECIMAL(18,2) NOT NULL," +
                    "tax_amount DECIMAL(18,2) NOT NULL," +
                    "issue_date VARCHAR(16) NOT NULL," +
                    "status VARCHAR(20) NOT NULL," +
                    "remark VARCHAR(255)," +
                    "created_at VARCHAR(32) NOT NULL" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            statement.execute("CREATE TABLE IF NOT EXISTS operation_log (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "username VARCHAR(64)," +
                    "module VARCHAR(32) NOT NULL," +
                    "action VARCHAR(32) NOT NULL," +
                    "detail VARCHAR(500)," +
                    "created_at VARCHAR(32) NOT NULL" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        }
    }
}
