<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    if (request.getAttribute("subjectStat") == null) {
        request.getRequestDispatcher("/stat").forward(request, response);
        return;
    }
    request.setAttribute("activeNav", "stat");
    request.setAttribute("pageTitle", "统计报表");
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="page-head">
    <h1>统计报表</h1>
    <p>班级整体平均分、及格率、分数段分布、各科对比与学生排名，全部由 SQL 聚合实时计算。</p>
    <div class="page-actions">
        <button type="button" class="btn btn-outline btn-sm no-print" onclick="window.print()">🖨 打印报表</button>
        <a class="btn btn-outline btn-sm no-print" href="${pageContext.request.contextPath}/export">⬇ 导出 Excel</a>
    </div>
</div>

<!-- 报表摘要：一行文字，和首页的概况卡片区分开 -->
<div class="card">
    <div class="card-head">
        <div>
            <h2><span class="dot"></span>报表摘要</h2>
            <div class="card-sub">及格线 60 分，优秀线 90 分；下方为完整的分数段、排名与各科对比</div>
        </div>
    </div>
    <div class="report-summary">
        <span>成绩记录 <b>${totalCount}</b> 条</span>
        <span>学生 <b><fmt:formatNumber value="${studentCount}" maxFractionDigits="0"/></b> 人</span>
        <span>班级平均分 <b><fmt:formatNumber value="${classAvg}" maxFractionDigits="2"/></b></span>
        <span>及格率 <b><fmt:formatNumber value="${classPassRate}" maxFractionDigits="2"/>%</b></span>
        <span>优秀率 <b><fmt:formatNumber value="${classExcellentRate}" maxFractionDigits="2"/>%</b></span>
        <span>最高分 <b><fmt:formatNumber value="${maxScore}" maxFractionDigits="1"/></b></span>
        <span>最低分 <b><fmt:formatNumber value="${minScore}" maxFractionDigits="1"/></b></span>
    </div>
</div>

<div class="grid-2">
    <!-- 分数段分布 -->
    <div class="card">
        <div class="card-head">
            <div>
                <h2><span class="dot"></span>分数段分布</h2>
                <div class="card-sub">按全部成绩记录统计</div>
            </div>
        </div>
        <c:choose>
            <c:when test="${empty distribution || totalCount == 0}">
                <div class="empty"><span class="emoji">📊</span><p>暂无成绩数据</p></div>
            </c:when>
            <c:otherwise>
                <div class="dist">
                    <c:forEach var="d" items="${distribution}">
                        <div class="dist-row">
                            <div class="dist-label">${d.label}</div>
                            <div class="dist-track">
                                <div class="dist-fill ${d.css}" style="width:${d.pct}%"></div>
                            </div>
                            <div class="dist-num"><b>${d.count}</b> 条 · ${d.pct}%</div>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div>

    <!-- 学生排名 -->
    <div class="card">
        <div class="card-head">
            <div>
                <h2><span class="dot"></span>学生排名</h2>
                <div class="card-sub">按平均分排序（前 ${fn:length(ranking)} 名）</div>
            </div>
        </div>
        <c:choose>
            <c:when test="${empty ranking}">
                <div class="empty"><span class="emoji">🏅</span><p>暂无排名数据</p></div>
            </c:when>
            <c:otherwise>
                <ul class="rank-list">
                    <c:forEach var="r" items="${ranking}" varStatus="st">
                        <li>
                            <span class="rank-no ${st.index == 0 ? 'gold' : (st.index == 1 ? 'silver' : (st.index == 2 ? 'bronze' : ''))}">${st.index + 1}</span>
                            <span class="rank-name">${r.studentName}<small>${r.studentId} · ${r.count} 门</small></span>
                            <span class="rank-score"><fmt:formatNumber value="${r.avg}" maxFractionDigits="2"/></span>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<!-- 各科统计 -->
<div class="card">
    <div class="card-head">
        <div>
            <h2><span class="dot"></span>各科平均分与及格率</h2>
            <div class="card-sub">条形长度表示平均分（满分 100），进度条表示及格率</div>
        </div>
    </div>
    <div class="table-wrap">
        <table class="table">
            <thead>
                <tr>
                    <th>科目</th>
                    <th>参考人数</th>
                    <th>平均分</th>
                    <th>平均分分布</th>
                    <th>及格率</th>
                    <th>及格率分布</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="s" items="${subjectStat}">
                    <tr>
                        <td><span class="chip">${s.subject}</span></td>
                        <td class="num">${s.count}</td>
                        <td class="num"><strong><fmt:formatNumber value="${s.avg}" maxFractionDigits="2"/></strong></td>
                        <td>
                            <div class="progress-line">
                                <div class="progress-bar" style="flex:1;">
                                    <div class="progress-fill" style="width:${s.avg}%"></div>
                                </div>
                                <span class="progress-text">${s.avg}</span>
                            </div>
                        </td>
                        <td class="num"><fmt:formatNumber value="${s.passRate}" maxFractionDigits="2"/>%</td>
                        <td>
                            <div class="progress-line">
                                <div class="progress-bar" style="flex:1;">
                                    <div class="progress-fill ${s.passRate >= 60 ? 'bg-success' : (s.passRate >= 40 ? 'bg-warn' : 'bg-danger')}"
                                         style="width:${s.passRate}%"></div>
                                </div>
                                <span class="progress-text">${s.passRate}%</span>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty subjectStat}">
                    <tr><td colspan="6">
                        <div class="empty"><span class="emoji">📚</span><p>暂无统计数据</p></div>
                    </td></tr>
                </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
