<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    request.setAttribute("activeNav", "");
    request.setAttribute("pageTitle", "没有访问权限");
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="card" style="max-width:640px;margin:60px auto;text-align:center;">
    <div style="font-size:52px;line-height:1;">🔒</div>
    <h2 style="justify-content:center;margin-top:14px;font-size:22px;">没有访问权限</h2>
    <p class="text-muted" style="margin-top:10px;">
        ${forbidMessage}
        <c:if test="${not empty forbidUser}">
            <br>当前登录：${forbidRole}&nbsp;<b>${forbidUser}</b>
        </c:if>
    </p>
    <p class="card-tip" style="text-align:left;">
        💡 教师端与统计报表只对教师开放。如果你是教师，请退出后用教师账号重新登录；
        学生账号只能查看和导出自己的成绩。
    </p>
    <div class="form-actions" style="justify-content:center;">
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/logout">退出并切换账号</a>
        <c:if test="${sessionScope.loginRole == 'STUDENT'}">
            <a class="btn btn-outline" href="${pageContext.request.contextPath}/student">我的成绩</a>
        </c:if>
        <a class="btn btn-ghost" href="${pageContext.request.contextPath}/home">返回首页</a>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
