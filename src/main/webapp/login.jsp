<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    // 直接访问 /login.jsp 时先交给 LoginServlet，保持入口统一
    if (request.getAttribute("demoHint") == null) {
        request.getRequestDispatcher("/login").forward(request, response);
        return;
    }
    request.setAttribute("activeNav", "");
    request.setAttribute("pageTitle", "登录");
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="page-head" style="margin-top:8px;">
    <h1>登录</h1>
    <p>教师端录入、统计报表、导出与学生成绩查询需要登录后才能使用。</p>
</div>

<div class="login-wrap">
    <div class="card login-card">
        <div class="card-head" style="justify-content:center;">
            <div>
                <h2 style="justify-content:center;"><span class="dot"></span>账号登录</h2>
                <div class="card-sub" style="text-align:center;">教师用教师账号，学生用本人学号登录</div>
            </div>
        </div>

        <c:if test="${not empty error}">
            <div class="alert alert-danger" style="margin:0 0 16px;">
                <span>⚠️</span><span>${error}</span>
            </div>
        </c:if>

        <form action="${pageContext.request.contextPath}/login" method="post" class="login-form">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <input type="hidden" name="redirect" value="${fn:escapeXml(redirect)}">
            <div class="form-group">
                <label for="username">账号</label>
                <input type="text" id="username" name="username" value="${fn:escapeXml(username)}"
                       placeholder="教师账号，或学生学号" required maxlength="50"
                       autocomplete="username" autofocus>
            </div>
            <div class="form-group">
                <label for="password">密码</label>
                <input type="password" id="password" name="password"
                       placeholder="请输入密码" required maxlength="50" autocomplete="current-password">
            </div>
            <div class="form-actions" style="justify-content:center;margin-top:20px;">
                <button type="submit" class="btn btn-primary" style="min-width:160px;">登录</button>
            </div>
        </form>

        <c:if test="${demoHint}">
            <div class="card-tip" style="text-align:left;">
                💡 演示账号：教师 <b>${fn:escapeXml(demoTeacher)}</b> / <b>${fn:escapeXml(demoTeacherPwd)}</b>
                ；学生用本人学号（如 <b>2024001</b>）/ <b>${fn:escapeXml(demoStudentPwd)}</b>。
                账号密码可在 <b>application.properties</b> 中修改。
            </div>
        </c:if>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
