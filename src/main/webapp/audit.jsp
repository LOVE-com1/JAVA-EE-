<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    if (request.getAttribute("logs") == null) {
        request.getRequestDispatcher("/audit").forward(request, response);
        return;
    }
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="page-head">
    <h1>操作日志</h1>
    <p>登录、录入、删除、导出等关键操作都会留痕，用于事后追溯与安全检查。</p>
    <div class="page-actions">
        <button type="button" class="btn btn-outline btn-sm no-print" onclick="window.print()">🖨 打印</button>
        <a class="btn btn-outline btn-sm" href="${pageContext.request.contextPath}/teacher">返回教师录入</a>
    </div>
</div>

<div class="card">
    <div class="card-head">
        <div>
            <h2><span class="dot"></span>最近 ${limit} 条操作</h2>
            <div class="card-sub">共 ${logCount} 条记录，按时间倒序显示</div>
        </div>
    </div>
    <div class="table-wrap">
        <table class="table">
            <thead>
                <tr>
                    <th>时间</th>
                    <th>角色</th>
                    <th>账号</th>
                    <th>操作</th>
                    <th>详情</th>
                    <th>来源 IP</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="log" items="${logs}">
                    <tr>
                        <td class="time">${log.createdAt}</td>
                        <td><span class="chip">${log.role == 'TEACHER' ? '教师' : (log.role == 'STUDENT' ? '学生' : '访客')}</span></td>
                        <td class="num">${log.actor}</td>
                        <td>
                            <span class="badge ${fn:contains(log.action, '成功') || fn:contains(log.action, '保存成绩') || fn:contains(log.action, '删除成绩') || fn:contains(log.action, '导出') ? 'badge-success' : 'badge-danger'}">
                                ${log.action}
                            </span>
                        </td>
                        <td>${log.detail}</td>
                        <td class="time">${log.ip}</td>
                    </tr>
                </c:forEach>
                <c:if test="${empty logs}">
                    <tr><td colspan="6">
                        <div class="empty"><span class="emoji">🗂</span><p>还没有操作记录</p></div>
                    </td></tr>
                </c:if>
            </tbody>
        </table>
    </div>
    <div class="card-tip">💡 日志表为 audit_log，包含 actor（账号）、role（角色）、action（操作）、detail（详情）、ip、created_at 六个业务字段。</div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
