package com.grade.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 数据库连接工具。
 *
 * 连接参数读取优先级：
 *   1. 启动参数 -Ddb.url=...（方便在 IDEA 的 VM options 里临时覆盖）
 *   2. 环境变量 DB_URL / DB_USER / DB_PASSWORD
 *   3. classpath 下的 application.properties
 */
public class DBUtil {

    private static final String CONFIG_FILE = "application.properties";
    private static final Properties properties = new Properties();

    static {
        try (InputStream input = DBUtil.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (input != null) {
                // 按 UTF-8 读取，配置文件里写中文注释也不会乱码
                properties.load(new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8));
            }
            Class.forName("com.mysql.cj.jdbc.Driver");
            // 数据库没启动时不要卡太久，直接抛出异常进入错误页
            DriverManager.setLoginTimeout(5);
        } catch (ClassNotFoundException | IOException e) {
            throw new IllegalStateException("初始化数据库驱动失败，请确认 pom.xml 中有 mysql-connector-j 依赖", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        String url = value("db.url", "DB_URL");
        String user = value("db.user", "DB_USER");
        String password = value("db.password", "DB_PASSWORD");
        if (url == null || url.isEmpty()) {
            throw new SQLException("未配置数据库连接地址：请检查 src/main/resources/application.properties");
        }
        return DriverManager.getConnection(url, user, password);
    }

    /** 依次读取系统属性、环境变量、配置文件 */
    private static String value(String key, String envKey) {
        String v = System.getProperty(key);
        if (v != null && !v.trim().isEmpty()) {
            return v.trim();
        }
        v = System.getenv(envKey);
        if (v != null && !v.trim().isEmpty()) {
            return v.trim();
        }
        v = properties.getProperty(key);
        return v == null ? null : v.trim();
    }

    public static void close(AutoCloseable... resources) {
        for (AutoCloseable c : resources) {
            if (c != null) {
                try {
                    c.close();
                } catch (Exception ignored) {
                }
            }
        }
    }
}
