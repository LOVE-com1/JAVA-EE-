package com.grade.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * 读取 classpath 下的 application.properties，供登录账号等配置使用。
 *
 * 取值的优先级：
 *   1. 启动参数 -Dkey=value（IDEA 的 VM options 里可临时覆盖）
 *   2. 环境变量（把 key 中的点换成下划线并大写，例如 auth.teacher.password → AUTH_TEACHER_PASSWORD）
 *   3. application.properties
 */
public final class AppConfig {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = AppConfig.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in != null) {
                PROPS.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取 application.properties 失败", e);
        }
    }

    private AppConfig() {
    }

    public static String get(String key, String defaultValue) {
        String v = System.getProperty(key);
        if (v != null && !v.trim().isEmpty()) {
            return v.trim();
        }
        v = System.getenv(key.toUpperCase().replace('.', '_'));
        if (v != null && !v.trim().isEmpty()) {
            return v.trim();
        }
        v = PROPS.getProperty(key);
        return (v == null || v.trim().isEmpty()) ? defaultValue : v.trim();
    }

    public static String get(String key) {
        return get(key, "");
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String v = get(key, String.valueOf(defaultValue));
        return "true".equalsIgnoreCase(v) || "1".equals(v);
    }
}
