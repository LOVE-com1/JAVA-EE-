package com.grade.util;

/**
 * 登录相关的常量与账号校验工具。
 *
 * 账号配置在 application.properties 中，改配置不用改代码：
 *   auth.teacher.username  教师账号（默认 teacher）
 *   auth.teacher.password  教师密码，支持 pbkdf2 哈希（默认明文 123456，仅课堂演示）
 *   auth.student.password  学生密码（所有学生通用，同样支持哈希）
 *   auth.show.demo.hint    登录页是否显示演示账号（默认 true）
 *   auth.login.max.fail    连续失败次数上限（默认 5）
 *   auth.login.lock.minutes 达到上限后锁定时长（默认 5 分钟）
 *
 * 学生登录时用户名就是学号，且学号必须已经在成绩表中存在，否则不允许登录。
 * 密码校验统一走 PasswordUtil：配置值是 pbkdf2$ 开头则按哈希校验，否则按明文比较。
 */
public final class AuthUtil {

    public static final String ROLE_TEACHER = "TEACHER";
    public static final String ROLE_STUDENT = "STUDENT";

    /** session 中保存的键名 */
    public static final String SESSION_USER = "loginUser";
    public static final String SESSION_ROLE = "loginRole";
    public static final String SESSION_NAME = "loginName";
    public static final String SESSION_STUDENT_ID = "loginStudentId";

    private AuthUtil() {
    }

    public static String teacherUsername() {
        return AppConfig.get("auth.teacher.username", "teacher");
    }

    public static String teacherPassword() {
        return AppConfig.get("auth.teacher.password", "123456");
    }

    public static String studentPassword() {
        return AppConfig.get("auth.student.password", "123456");
    }

    public static boolean showDemoHint() {
        return AppConfig.getBoolean("auth.show.demo.hint", true);
    }

    /** 连续失败多少次后锁定 */
    public static int maxFailTimes() {
        try {
            return Integer.parseInt(AppConfig.get("auth.login.max.fail", "5"));
        } catch (NumberFormatException e) {
            return 5;
        }
    }

    /** 锁定分钟数 */
    public static int lockMinutes() {
        try {
            return Integer.parseInt(AppConfig.get("auth.login.lock.minutes", "5"));
        } catch (NumberFormatException e) {
            return 5;
        }
    }

    /** 是否教师账号（用户名不区分大小写） */
    public static boolean isTeacherAccount(String username) {
        return username != null && teacherUsername().equalsIgnoreCase(username.trim());
    }

    /** 教师密码是否正确 */
    public static boolean checkTeacherPassword(String password) {
        return PasswordUtil.matches(password, teacherPassword());
    }

    /** 学生密码是否正确 */
    public static boolean checkStudentPassword(String password) {
        return PasswordUtil.matches(password, studentPassword());
    }

    /** 角色中文名，用于页面与日志 */
    public static String roleLabel(String role) {
        if (ROLE_TEACHER.equals(role)) {
            return "教师";
        }
        if (ROLE_STUDENT.equals(role)) {
            return "学生";
        }
        return "访客";
    }
}
