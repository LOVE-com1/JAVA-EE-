package com.grade.util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * CSRF 防护令牌：为每个会话生成一次性随机令牌，表单以隐藏域 _csrf 提交，
 * CsrfFilter 在处理 POST 请求前校验，防止跨站伪造提交（删除、录入等写操作）。
 */
public final class CsrfUtil {

    public static final String PARAM = "_csrf";
    private static final String SESSION_KEY = "csrfToken";

    private CsrfUtil() {
    }

    /** 取当前会话的令牌，没有则生成（会创建 session） */
    public static String token(HttpSession session) {
        Object existing = session.getAttribute(SESSION_KEY);
        if (existing instanceof String && !((String) existing).isEmpty()) {
            return (String) existing;
        }
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_KEY, token);
        return token;
    }

    /** 便捷方法：页面里直接 ${csrfToken} 使用 */
    public static String token(HttpServletRequest request) {
        return token(request.getSession(true));
    }

    /** 校验表单提交的令牌 */
    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object expected = session.getAttribute(SESSION_KEY);
        String actual = request.getParameter(PARAM);
        return expected instanceof String && expected.equals(actual);
    }

    /** 登录成功后更换令牌，避免旧页面继续可用 */
    public static void rotate(HttpSession session) {
        session.removeAttribute(SESSION_KEY);
        token(session);
    }
}
