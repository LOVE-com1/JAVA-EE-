package com.grade.service;

import com.grade.dao.AuditDAO;
import com.grade.util.AuthUtil;

import javax.servlet.http.HttpServletRequest;

/**
 * 审计服务：把「写操作日志」从各 Servlet 中抽离到服务层。
 *
 * 解耦目的：
 *   - Servlet 只负责接收请求、编排业务与回显结果，不再直接持有 AuditDAO、
 *     不再拼接 IP / 角色 / 详情等日志字段；
 *   - 日志的写入规则（截断、失败不阻断业务、字段补齐）统一收敛在本类，
 *     后续要换成异步队列、切面或独立归档服务时，只改这一层，不动 Servlet。
 *
 * 说明：本项目为轻量 Servlet 应用，服务层是对 DAO 的薄封装（未引入 EJB / Spring），
 * 与原「审计写入失败不阻断主业务」的行为保持一致。
 */
public class AuditService {

    private final AuditDAO auditDAO = new AuditDAO();

    /**
     * 记录一次操作（从请求中取账号、角色、IP）。
     *
     * @param req    当前请求（用于取 session 身份与来源 IP）
     * @param action 操作类型，如「保存成绩」「删除成绩」「导出成绩」「登录成功」
     * @param detail 操作详情，如学号、姓名、科目、分数
     */
    public void record(HttpServletRequest req, String action, String detail) {
        String actor = sessionString(req, AuthUtil.SESSION_USER);
        String role = sessionString(req, AuthUtil.SESSION_ROLE);
        auditDAO.record(actor, role, action, detail, ipOf(req));
    }

    /**
     * 记录一次操作（显式传入身份，用于登录流程中 session 尚未写入身份的场景）。
     */
    public void record(String actor, String role, String action, String detail, String ip) {
        auditDAO.record(actor, role, action, detail, ip);
    }

    private static String sessionString(HttpServletRequest req, String key) {
        Object value = req == null ? null : req.getSession(false) == null
                ? null : req.getSession(false).getAttribute(key);
        return value == null ? "" : String.valueOf(value);
    }

    /** 取客户端 IP，兼容反向代理的 X-Forwarded-For */
    private static String ipOf(HttpServletRequest req) {
        if (req == null) {
            return "";
        }
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr() == null ? "" : req.getRemoteAddr();
    }
}
