<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    request.setAttribute("activeNav", "");
    request.setAttribute("pageTitle", "出错了");
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="card" style="max-width:640px;margin:60px auto;text-align:center;">
    <div style="font-size:52px;line-height:1;">⚠️</div>
    <h2 style="justify-content:center;margin-top:14px;font-size:22px;">
        页面暂时无法访问
    </h2>
    <p class="text-muted" style="margin-top:8px;">
        状态码：<b><c:out value="${requestScope['javax.servlet.error.status_code']}" default="500"/></b>
        <c:if test="${not empty requestScope['javax.servlet.error.request_uri']}">
            <br>请求地址：<c:out value="${requestScope['javax.servlet.error.request_uri']}"/>
        </c:if>
        <c:if test="${not empty requestScope['javax.servlet.error.message']}">
            <br>错误信息：<c:out value="${requestScope['javax.servlet.error.message']}"/>
        </c:if>
    </p>
    <p class="card-tip" style="text-align:left;">
        💡 常见原因：MySQL 服务未启动、application.properties 中的账号密码不正确，或数据库 grade_db 还没有导入 sql/grade_db.sql。请检查后刷新页面。
    </p>
    <div class="form-actions" style="justify-content:center;">
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/home">返回首页</a>
        <a class="btn btn-outline" href="javascript:location.reload()">刷新重试</a>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
