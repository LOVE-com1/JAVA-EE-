<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%
    // 直接访问 /home.jsp 时先转发到 HomeServlet，由 Servlet 准备数据
    if (request.getAttribute("totalCount") == null) {
        request.getRequestDispatcher("/home").forward(request, response);
        return;
    }
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="page-head">
    <h1>班级成绩管理系统</h1>
    <p>工作台入口：先看整体概况，再按角色进入录入、查询或导出；详细图表与排名请到统计报表。</p>
    <div class="page-actions">
        <c:choose>
            <c:when test="${sessionScope.loginRole == 'TEACHER'}">
                <a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/teacher">📝 录入成绩</a>
                <a class="btn btn-outline btn-sm" href="${pageContext.request.contextPath}/stat">📈 统计报表</a>
                <a class="btn btn-outline btn-sm" href="${pageContext.request.contextPath}/export">⬇ 导出 Excel</a>
            </c:when>
            <c:when test="${sessionScope.loginRole == 'STUDENT'}">
                <a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/student">🎓 我的成绩单</a>
            </c:when>
            <c:otherwise>
                <a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/login">🔐 登录后使用</a>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<c:if test="${empty sessionScope.loginRole}">
    <div class="alert alert-info">
        <span>🔐</span>
        <span>教师录入、统计报表、导出与学生查询都需要登录后才能使用，登录后按角色显示对应入口。</span>
    </div>
</c:if>

<!-- 概况：只放整体数字，图表与排名集中在统计报表 -->
<div class="card">
    <div class="card-head">
        <div>
            <h2><span class="dot"></span>整体概况</h2>
            <div class="card-sub">及格线 60 分 · 优秀线 90 分 · 详细各科与分数段分析见统计报表</div>
        </div>
        <a class="btn-link" href="${pageContext.request.contextPath}/stat">查看统计报表 →</a>
    </div>
    <div class="stat-row">
        <div class="stat-box tone-sky">
            <div class="stat-label">学生人数</div>
            <div class="stat-value"><fmt:formatNumber value="${studentCount}" maxFractionDigits="0"/><small>人</small></div>
            <div class="stat-foot">按学号去重统计</div>
        </div>
        <div class="stat-box tone-indigo">
            <div class="stat-label">成绩记录</div>
            <div class="stat-value">${totalCount}<small>条</small></div>
            <div class="stat-foot">全部科目成绩</div>
        </div>
        <div class="stat-box tone-violet">
            <div class="stat-label">班级平均分</div>
            <div class="stat-value"><fmt:formatNumber value="${classAvg}" maxFractionDigits="2"/></div>
            <div class="stat-foot">全科平均</div>
        </div>
        <div class="stat-box tone-green">
            <div class="stat-label">班级及格率</div>
            <div class="stat-value"><fmt:formatNumber value="${classPassRate}" maxFractionDigits="2"/><small>%</small></div>
            <div class="stat-foot">60 分及以上占比</div>
        </div>
        <div class="stat-box tone-amber">
            <div class="stat-label">优秀率</div>
            <div class="stat-value"><fmt:formatNumber value="${classExcellentRate}" maxFractionDigits="2"/><small>%</small></div>
            <div class="stat-foot">90 分及以上占比</div>
        </div>
    </div>
</div>

<!-- 快捷入口 -->
<div class="card">
    <div class="card-head">
        <div>
            <h2><span class="dot"></span>快捷入口</h2>
            <div class="card-sub">按角色进入对应功能</div>
        </div>
    </div>
    <div class="quick-grid">
        <c:if test="${sessionScope.loginRole != 'STUDENT'}">
            <a class="quick-card" href="${pageContext.request.contextPath}/teacher">
                <span class="qi">📝</span>
                <strong>教师录入</strong>
                <span>录入、更新、删除成绩</span>
            </a>
        </c:if>
        <a class="quick-card" href="${pageContext.request.contextPath}/student">
            <span class="qi">🔍</span>
            <strong>${sessionScope.loginRole == 'STUDENT' ? '我的成绩' : '学生查询'}</strong>
            <span>${sessionScope.loginRole == 'STUDENT' ? '查看本人成绩单' : '按学号查看成绩单'}</span>
        </a>
        <c:if test="${sessionScope.loginRole != 'STUDENT'}">
            <a class="quick-card" href="${pageContext.request.contextPath}/stat">
                <span class="qi">📈</span>
                <strong>统计报表</strong>
                <span>分数段、排名、各科对比</span>
            </a>
            <a class="quick-card" href="${pageContext.request.contextPath}/export">
                <span class="qi">⬇</span>
                <strong>导出成绩</strong>
                <span>Excel 表格，直接打开</span>
            </a>
        </c:if>
    </div>
</div>

<!-- 最近录入 -->
<div class="card">
    <div class="card-head">
        <div>
            <h2><span class="dot"></span>最近录入</h2>
            <div class="card-sub">按录入时间倒序，显示最新 6 条</div>
        </div>
        <c:if test="${sessionScope.loginRole != 'STUDENT'}">
            <a class="btn-link" href="${pageContext.request.contextPath}/teacher">前往录入 →</a>
        </c:if>
    </div>
    <div class="table-wrap">
        <table class="table">
            <thead>
                <tr>
                    <th>学号</th>
                    <th>姓名</th>
                    <th>科目</th>
                    <th>成绩</th>
                    <th>等级</th>
                    <th>录入时间</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="s" items="${recentList}">
                    <tr>
                        <td class="num">${s.studentId}</td>
                        <td class="name-cell">${s.studentName}</td>
                        <td><span class="chip">${s.subject}</span></td>
                        <td>
                            <span class="badge ${s.pass ? 'badge-success' : 'badge-danger'}">
                                <fmt:formatNumber value="${s.score}" maxFractionDigits="1"/>
                            </span>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${s.score >= 90}"><span class="level level-a">优秀</span></c:when>
                                <c:when test="${s.score >= 80}"><span class="level level-b">良好</span></c:when>
                                <c:when test="${s.score >= 70}"><span class="level level-c">中等</span></c:when>
                                <c:when test="${s.score >= 60}"><span class="level level-d">及格</span></c:when>
                                <c:otherwise><span class="level level-e">不及格</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td class="time">${s.inputTime}</td>
                    </tr>
                </c:forEach>
                <c:if test="${empty recentList}">
                    <tr><td colspan="6">
                        <div class="empty"><span class="emoji">📋</span><p>还没有成绩数据，先去教师端录入第一条吧</p></div>
                    </td></tr>
                </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
