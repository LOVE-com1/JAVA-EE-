package com.grade.filter;

import com.grade.util.CsrfUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * CSRF 校验：所有 POST 请求必须携带与当前会话一致的 _csrf 令牌。
 *
 * 令牌由页面隐藏域提交（见 login.jsp / teacher.jsp），校验失败时：
 *   - 已登录：返回 403 提示页
 *   - 未登录：回到登录页并提示页面已过期
 */
@WebFilter(filterName = "CsrfFilter", urlPatterns = "/*")
public class CsrfFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
        // 无需初始化参数
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        if ("POST".equalsIgnoreCase(req.getMethod()) && !CsrfUtil.isValid(req)) {
            if (req.getSession(false) != null
                    && req.getSession(false).getAttribute("loginRole") != null) {
                req.setAttribute("forbidMessage", "表单已过期或来源校验失败，请回到页面重新提交");
                req.setAttribute("forbidRole", "已登录");
                req.setAttribute("forbidUser", req.getSession(false).getAttribute("loginUser"));
                req.setAttribute("activeNav", "");
                req.setAttribute("pageTitle", "请求已失效");
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                req.getRequestDispatcher("/forbidden.jsp").forward(req, resp);
            } else {
                resp.sendRedirect(req.getContextPath() + "/login?expired=1");
            }
            return;
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // 无资源需要释放
    }
}
