package com.grade.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 密码哈希工具：PBKDF2WithHmacSHA256 + 随机盐 + 迭代 12 万次。
 *
 * 配置文件里保存的格式为：
 *   pbkdf2$120000$<base64盐>$<base64摘要>
 *
 * 生成方式（命令行）：
 *   mvn -q compile
 *   java -cp target/classes com.grade.util.PasswordUtil 新密码
 * 把输出的整行字符串填到 application.properties 对应项即可。
 *
 * 兼容策略：配置里不是以 pbkdf2$ 开头的值按明文比较，方便课程演示时直接写 123456；
 * 正式使用时请改用哈希值，并在《安全自查表》中说明。
 */
public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 120_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    private PasswordUtil() {
    }

    /** 生成哈希串 */
    public static String hash(String plain) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        byte[] digest = pbkdf2(plain, salt, ITERATIONS);
        return PREFIX + "$" + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(digest);
    }

    /** 校验明文与配置值是否匹配 */
    public static boolean matches(String plain, String stored) {
        if (plain == null || stored == null) {
            return false;
        }
        String value = stored.trim();
        if (!value.startsWith(PREFIX + "$")) {
            // 兼容明文配置（仅用于课堂演示，正式环境请用哈希）
            return value.equals(plain);
        }
        String[] parts = value.split("\\$");
        if (parts.length != 4) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = pbkdf2(plain, salt, iterations);
            return MessageDigest.isEqual(expected, actual);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static byte[] pbkdf2(String plain, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(plain.toCharArray(), salt, iterations, KEY_BITS);
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("密码哈希计算失败：" + e.getMessage(), e);
        }
    }

    /** 命令行生成哈希：java -cp target/classes com.grade.util.PasswordUtil 明文密码 */
    public static void main(String[] args) {
        String plain = args.length > 0 ? args[0] : "123456";
        System.out.println(hash(plain));
    }
}
