package com.grade.servlet;

import com.grade.dao.AuditDAO;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 操作日志：/audit —— 教师查看最近的操作记录（登录、录入、删除、导出）。
 * 只对教师开放，权限由 AuthFilter 统一控制。
 */
@WebServlet(name = "AuditServlet", urlPatterns = "/audit")
public class AuditServlet extends HttpServlet {

    /** 页面上显示的最近条数 */
    private static final int LIMIT = 100;

    private final AuditDAO auditDAO = new AuditDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        req.setAttribute("logs", auditDAO.findRecent(LIMIT));
        req.setAttribute("logCount", auditDAO.countAll());
        req.setAttribute("limit", LIMIT);

        req.setAttribute("activeNav", "audit");
        req.setAttribute("pageTitle", "操作日志");
        req.getRequestDispatcher("/audit.jsp").forward(req, resp);
    }
}
