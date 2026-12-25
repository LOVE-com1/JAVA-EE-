package com.grade.servlet;

import com.grade.dao.ScoreDAO;
import com.grade.model.Score;
import com.grade.service.AuditService;
import com.grade.util.AuthUtil;
import com.grade.util.CsrfUtil;
import com.grade.util.Validation;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

/**
 * 登录：/login
 *   GET  显示登录页
 *   POST 校验账号密码，成功后写入 session 并跳回原本要访问的页面
 *
 * 安全措施：
 *   1. 连续失败达到上限（默认 5 次）后锁定一段时间（默认 5 分钟），防暴力破解
 *   2. 登录成功后更换 session（防 session 固定攻击）并轮换 CSRF 令牌
 *   3. 登录成功 / 失败 / 锁定都写入审计日志（audit_log）
 */
@WebServlet(name = "LoginServlet", urlPatterns = "/login")
public class LoginServlet extends HttpServlet {

    private static final String FAIL_COUNT = "loginFailCount";
    private static final String LOCK_UNTIL = "loginLockUntil";

    private final ScoreDAO dao = new ScoreDAO();
    private final AuditService auditService = new AuditService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        prepare(req);
        if ("1".equals(req.getParameter("expired"))) {
            req.setAttribute("error", "页面已过期，请重新登录后再操作。");
        }
        req.getRequestDispatcher("/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String username = trim(req.getParameter("username"));
        String password = trim(req.getParameter("password"));
        String redirect = safeRedirect(req.getParameter("redirect"));

        prepare(req);
        req.setAttribute("username", username);
        req.setAttribute("redirect", redirect);

        HttpSession session = req.getSession();
        long now = System.currentTimeMillis();

        // 1) 锁定判断
        Object lockUntil = session.getAttribute(LOCK_UNTIL);
        if (lockUntil instanceof Long && now < (Long) lockUntil) {
            long seconds = ((Long) lockUntil - now) / 1000 + 1;
            req.setAttribute("error", "连续登录失败次数过多，请在 " + seconds + " 秒后再试。");
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
            return;
        }

        // 2) 字段级校验
        String fieldError = Validation.checkCredential(username, "账号");
        if (fieldError == null) {
            fieldError = Validation.checkCredential(password, "密码");
        }
        if (fieldError != null) {
            req.setAttribute("error", fieldError);
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
            return;
        }

        // 3) 教师账号
        if (AuthUtil.isTeacherAccount(username)) {
            if (AuthUtil.checkTeacherPassword(password)) {
                login(req, username, AuthUtil.ROLE_TEACHER, "教师", null);
                auditService.record(username, AuthUtil.ROLE_TEACHER, "登录成功", "教师账号登录", ipOf(req));
                resp.sendRedirect(req.getContextPath()
                        + ("".equals(redirect) ? "/teacher" : redirect));
                return;
            }
            fail(req, username, AuthUtil.ROLE_TEACHER, "教师账号或密码不正确，请重新输入。");
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
            return;
        }

        // 4) 学生账号：用户名 = 学号
        if (!AuthUtil.checkStudentPassword(password)) {
            fail(req, username, AuthUtil.ROLE_STUDENT, "账号或密码不正确，请重新输入。");
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
            return;
        }
        if (!dao.existsStudent(username)) {
            fail(req, username, AuthUtil.ROLE_STUDENT, "学号「" + username + "」不存在，请确认后再登录。");
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
            return;
        }

        List<Score> list = dao.findByStudentId(username);
        String name = list.isEmpty() ? username : list.get(0).getStudentName();
        login(req, username, AuthUtil.ROLE_STUDENT, name, username);
        auditService.record(username, AuthUtil.ROLE_STUDENT, "登录成功", "学生 " + name + " 登录", ipOf(req));
        resp.sendRedirect(req.getContextPath()
                + ("".equals(redirect) ? "/student" : redirect));
    }

    /** 登录成功：写入 session 信息，并防止 session 固定攻击（换一个 session） */
    private void login(HttpServletRequest req, String username, String role,
                       String displayName, String studentId) {
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = req.getSession(true);
        session.setAttribute(AuthUtil.SESSION_USER, username);
        session.setAttribute(AuthUtil.SESSION_ROLE, role);
        session.setAttribute(AuthUtil.SESSION_NAME, displayName);
        if (studentId != null) {
            session.setAttribute(AuthUtil.SESSION_STUDENT_ID, studentId);
        }
        CsrfUtil.rotate(session);
    }

    /** 登录失败：累计次数，达到上限则锁定 */
    private void fail(HttpServletRequest req, String username, String role, String message) {
        HttpSession session = req.getSession();
        Integer count = (Integer) session.getAttribute(FAIL_COUNT);
        int next = count == null ? 1 : count + 1;
        session.setAttribute(FAIL_COUNT, next);

        auditService.record(username, role, "登录失败", "第 " + next + " 次密码校验未通过", ipOf(req));

        if (next >= AuthUtil.maxFailTimes()) {
            session.setAttribute(LOCK_UNTIL, System.currentTimeMillis() + AuthUtil.lockMinutes() * 60_000L);
            session.setAttribute(FAIL_COUNT, 0);
            req.setAttribute("error", "连续失败 " + next + " 次，账号已锁定 "
                    + AuthUtil.lockMinutes() + " 分钟，请稍后再试。");
            auditService.record(username, role, "账号锁定", "连续失败 " + next + " 次", ipOf(req));
        } else {
            req.setAttribute("error", message + "（还可以尝试 "
                    + (AuthUtil.maxFailTimes() - next) + " 次）");
        }
    }

    /** 登录页需要的演示提示、CSRF 令牌等信息 */
    private void prepare(HttpServletRequest req) {
        boolean hint = AuthUtil.showDemoHint();
        req.setAttribute("demoHint", hint);
        req.setAttribute("demoTeacher", AuthUtil.teacherUsername());
        req.setAttribute("demoTeacherPwd", hint ? demoPassword(AuthUtil.teacherPassword()) : "");
        req.setAttribute("demoStudentPwd", hint ? demoPassword(AuthUtil.studentPassword()) : "");
        req.setAttribute("csrfToken", CsrfUtil.token(req));
    }

    /** 密码配置为哈希时，演示提示只显示占位符，避免把哈希值贴到页面上 */
    private static String demoPassword(String configured) {
        return configured != null && configured.startsWith("pbkdf2$") ? "见配置文件" : configured;
    }

    /** 取客户端 IP，兼容反向代理 */
    private static String ipOf(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    /**
     * 只允许跳回本站的相对路径，避免被拼成外部链接（开放重定向）。
     */
    private static String safeRedirect(String raw) {
        if (raw == null) {
            return "";
        }
        String v = raw.trim();
        if (v.isEmpty() || !v.startsWith("/") || v.startsWith("//")
                || v.contains("://") || v.contains("\\")) {
            return "";
        }
        return v;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
