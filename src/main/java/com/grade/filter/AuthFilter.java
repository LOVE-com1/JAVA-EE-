package com.grade.filter;

import com.grade.util.AuthUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * 登录校验：教师端、学生端、统计、导出都必须登录后才能访问。
 *
 * - 未登录：跳转到 /login，并把原地址放在 redirect 参数里，登录后自动跳回
 * - 已登录但角色不够（学生访问教师端 / 统计）：显示无权限提示页
 * - 首页、登录页、样式文件不受限制
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = {
        "/teacher", "/student", "/stat", "/export", "/audit",
        "/teacher.jsp", "/student.jsp", "/stat.jsp", "/audit.jsp"
})
public class AuthFilter implements Filter {

    /** 仅教师可访问的功能 */
    private static final List<String> TEACHER_ONLY = Arrays.asList(
            "/teacher", "/stat", "/audit", "/teacher.jsp", "/stat.jsp", "/audit.jsp");

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // 不需要初始化参数
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);

        String role = session == null ? null : (String) session.getAttribute(AuthUtil.SESSION_ROLE);
        String path = req.getServletPath();

        // 1) 未登录 → 登录页，并记住原本要访问的地址
        if (role == null) {
            String target = path;
            String query = req.getQueryString();
            if (query != null && !query.isEmpty()) {
                target = target + "?" + query;
            }
            resp.sendRedirect(req.getContextPath() + "/login?redirect="
                    + URLEncoder.encode(target, StandardCharsets.UTF_8.name()));
            return;
        }

        // 2) 学生访问教师专属功能 → 无权限页
        if (TEACHER_ONLY.contains(path) && !AuthUtil.ROLE_TEACHER.equals(role)) {
            req.setAttribute("forbidMessage", "「" + titleOf(path) + "」只对教师开放");
            req.setAttribute("forbidRole", "学生");
            req.setAttribute("forbidUser", session.getAttribute(AuthUtil.SESSION_USER));
            req.setAttribute("activeNav", "");
            req.setAttribute("pageTitle", "没有访问权限");
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            req.getRequestDispatcher("/forbidden.jsp").forward(req, resp);
            return;
        }

        // 3) 教师访问学生页：允许（可按学号查看任意学生成绩）
        chain.doFilter(request, response);
    }

    private String titleOf(String path) {
        if (path.startsWith("/teacher")) {
            return "教师录入";
        }
        if (path.startsWith("/stat")) {
            return "统计报表";
        }
        if (path.startsWith("/audit")) {
            return "操作日志";
        }
        return "该功能";
    }

    @Override
    public void destroy() {
        // 无资源需要释放
    }
}
