<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    // 直接访问 /student.jsp 时，转发到 Servlet 初始化页面
    if (request.getAttribute("fromServlet") == null) {
        request.getRequestDispatcher("/student").forward(request, response);
        return;
    }
    request.setAttribute("activeNav", "student");
    request.setAttribute("pageTitle", "学生查询");
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="page-head">
    <h1>${sessionScope.loginRole == 'STUDENT' ? '我的成绩' : '学生查询'}</h1>
    <p>
        <c:choose>
            <c:when test="${sessionScope.loginRole == 'STUDENT'}">
                已登录学号 ${sessionScope.loginStudentId}，下面是你本人的各科成绩与班级平均分对比。
            </c:when>
            <c:otherwise>
                输入学号即可查看个人各科成绩、班级平均分对比与个人统计。
            </c:otherwise>
        </c:choose>
    </p>
</div>

<!-- 查询表单：学生登录后只能看自己，不再显示输入框 -->
<c:if test="${sessionScope.loginRole != 'STUDENT'}">
    <div class="card">
        <div class="card-head">
            <div>
                <h2><span class="dot"></span>成绩查询</h2>
                <div class="card-sub">学号由任课教师在录入时指定，如 2024001</div>
            </div>
        </div>
        <form action="${pageContext.request.contextPath}/student" method="get" class="form-row">
            <div class="form-group flex-2">
                <label for="studentId">学号</label>
                <input type="text" id="studentId" name="studentId" value="${studentId}"
                       placeholder="请输入你的学号" required maxlength="20" autocomplete="off">
            </div>
            <div class="form-group btn-group">
                <label>&nbsp;</label>
                <button type="submit" class="btn btn-primary">🔎 查询成绩</button>
            </div>
        </form>
        <c:if test="${not empty error}">
            <div class="alert alert-danger" style="margin-top:16px;margin-bottom:0;">
                <span>⚠️</span><span>${error}</span>
            </div>
        </c:if>
    </div>
</c:if>

<c:if test="${sessionScope.loginRole == 'STUDENT' && not empty error}">
    <div class="alert alert-danger"><span>⚠️</span><span>${error}</span></div>
</c:if>

<!-- 查询结果 -->
<c:if test="${not empty scoreList}">
    <div class="card">
        <div class="card-head">
            <div>
                <h2><span class="dot"></span>${studentName} 的成绩单</h2>
                <div class="card-sub">学号 ${studentId} · 共 ${fn:length(scoreList)} 门科目</div>
            </div>
            <div class="head-actions">
                <span class="chip">班级平均 <fmt:formatNumber value="${classAvg}" maxFractionDigits="2"/> 分</span>
                <a class="btn btn-outline btn-sm"
                   href="${pageContext.request.contextPath}/export?studentId=${studentId}">⬇ 导出成绩单</a>
            </div>
        </div>

        <div class="stat-row">
            <div class="stat-box tone-indigo">
                <div class="stat-label">个人平均分</div>
                <div class="stat-value"><fmt:formatNumber value="${avg}" maxFractionDigits="2"/></div>
                <div class="stat-foot">班级平均 <fmt:formatNumber value="${classAvg}" maxFractionDigits="2"/></div>
            </div>
            <div class="stat-box ${passRate >= 60 ? 'tone-green' : 'tone-red'}">
                <div class="stat-label">个人及格率</div>
                <div class="stat-value"><fmt:formatNumber value="${passRate}" maxFractionDigits="2"/><small>%</small></div>
                <div class="stat-foot">以 60 分为及格线</div>
            </div>
            <div class="stat-box tone-sky">
                <div class="stat-label">最高科目</div>
                <div class="stat-value" style="font-size:22px;">${bestSubject}</div>
                <div class="stat-foot"><fmt:formatNumber value="${bestScore}" maxFractionDigits="1"/> 分</div>
            </div>
            <div class="stat-box tone-amber">
                <div class="stat-label">薄弱科目</div>
                <div class="stat-value" style="font-size:22px;">${worstSubject}</div>
                <div class="stat-foot"><fmt:formatNumber value="${worstScore}" maxFractionDigits="1"/> 分</div>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-head">
            <div>
                <h2><span class="dot"></span>各科明细与班级对比</h2>
                <div class="card-sub">“与班级平均差”为正表示高于班级同科平均分</div>
            </div>
        </div>

        <div class="table-wrap">
            <table class="table">
                <thead>
                    <tr>
                        <th>科目</th>
                        <th>成绩</th>
                        <th>等级</th>
                        <th>状态</th>
                        <th>个人 / 班级平均</th>
                        <th>与班级平均差</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="s" items="${scoreList}">
                        <c:set var="sAvg" value="${subjectAvgMap[s.subject]}"/>
                        <tr>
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
                            <td>
                                <c:choose>
                                    <c:when test="${s.pass}"><span class="text-success">✅ 及格</span></c:when>
                                    <c:otherwise><span class="text-danger">❌ 不及格</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <div class="progress-line">
                                    <div class="progress-bar" style="flex:1;">
                                        <div class="progress-fill ${s.pass ? 'bg-success' : 'bg-danger'}"
                                             style="width:${s.score}%"></div>
                                    </div>
                                    <span class="progress-text">${s.score}</span>
                                </div>
                                <c:if test="${not empty sAvg}">
                                    <div class="progress-line mt-6">
                                        <div class="progress-bar" style="flex:1;">
                                            <div class="progress-fill bg-class" style="width:${sAvg}%"></div>
                                        </div>
                                        <span class="progress-text muted">班均 <fmt:formatNumber value="${sAvg}" maxFractionDigits="2"/></span>
                                    </div>
                                </c:if>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${empty sAvg}"><span class="text-muted">—</span></c:when>
                                    <c:when test="${diffMap[s.subject] > 0}">
                                        <span class="text-success">▲ +${diffMap[s.subject]}</span>
                                    </c:when>
                                    <c:when test="${diffMap[s.subject] < 0}">
                                        <span class="text-danger">▼ ${diffMap[s.subject]}</span>
                                    </c:when>
                                    <c:otherwise><span class="text-muted">— 持平</span></c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
        <div class="card-tip">💡 个人平均分与班级平均分对比、单科对比均为实时计算，数据更新后刷新页面即可。</div>
    </div>
</c:if>

<c:if test="${empty scoreList && empty error && sessionScope.loginRole != 'STUDENT'}">
    <div class="card">
        <div class="empty">
            <span class="emoji">🎓</span>
            <p>输入学号后即可查看成绩，试试查询 <b>2024001</b></p>
        </div>
    </div>
</c:if>

<c:if test="${empty scoreList && empty error && sessionScope.loginRole == 'STUDENT'}">
    <div class="card">
        <div class="empty">
            <span class="emoji">📭</span>
            <p>还没有你的成绩记录，请联系任课教师录入后再查看。</p>
        </div>
    </div>
</c:if>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
