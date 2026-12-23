<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%
    // 直接用 /teacher.jsp 访问时，转发到 Servlet 加载数据，避免列表为空
    if (request.getAttribute("scoreList") == null) {
        request.getRequestDispatcher("/teacher").forward(request, response);
        return;
    }
    request.setAttribute("activeNav", "teacher");
    request.setAttribute("pageTitle", "教师录入");
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="page-head">
    <h1>教师录入</h1>
    <p>录入或更新学生成绩，同一学生同一科目重复提交会自动覆盖旧分数。</p>
</div>

<c:if test="${not empty sessionScope.msg}">
    <div class="alert alert-${empty sessionScope.msgType ? 'success' : sessionScope.msgType}">
        <span>${sessionScope.msgType == 'danger' ? '⚠️' : '✅'}</span>
        <span>${sessionScope.msg}</span>
    </div>
    <c:remove var="msg" scope="session"/>
    <c:remove var="msgType" scope="session"/>
</c:if>

<!-- 概览 -->
<div class="card">
    <div class="stat-row">
        <div class="stat-box tone-indigo">
            <div class="stat-label">成绩记录</div>
            <div class="stat-value">${summaryCount}<small>条</small></div>
            <div class="stat-foot">当前库中全部成绩</div>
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
            <div class="stat-label">最高分</div>
            <div class="stat-value"><fmt:formatNumber value="${maxScore}" maxFractionDigits="1"/></div>
            <div class="stat-foot">最低分 <fmt:formatNumber value="${minScore}" maxFractionDigits="1"/></div>
        </div>
    </div>
</div>

<!-- 录入表单 -->
<div class="card" id="formCard">
    <div class="card-head">
        <div>
            <h2><span class="dot"></span><span id="formTitle">录入成绩</span></h2>
            <div class="card-sub">学号 + 姓名 + 科目 + 成绩，四项均为必填</div>
        </div>
        <button type="button" class="btn btn-ghost btn-sm" id="cancelEdit" style="display:none;">取消编辑</button>
    </div>
    <form action="${pageContext.request.contextPath}/teacher" method="post" class="form-row">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <div class="form-group">
            <label for="studentId">学号</label>
            <input type="text" id="studentId" name="studentId" placeholder="如：2024001" required maxlength="20">
        </div>
        <div class="form-group">
            <label for="studentName">姓名</label>
            <input type="text" id="studentName" name="studentName" placeholder="如：张三" required maxlength="50">
        </div>
        <div class="form-group">
            <label for="subject">科目</label>
            <input type="text" id="subject" name="subject" placeholder="如：数学" required maxlength="50" list="subjectOptions">
            <datalist id="subjectOptions">
                <c:forEach var="sub" items="${subjects}">
                    <option value="${sub}"></option>
                </c:forEach>
            </datalist>
        </div>
        <div class="form-group">
            <label for="score">成绩</label>
            <input type="number" id="score" name="score" step="0.5" min="0" max="100" placeholder="0 ~ 100" required>
        </div>
        <div class="form-group btn-group">
            <label>&nbsp;</label>
            <button type="submit" class="btn btn-primary">💾 保存成绩</button>
        </div>
    </form>
    <div class="card-tip">💡 同一学生同一科目再次提交将自动更新分数；点击列表中的“编辑”可把该条记录回填到上方表单。</div>
</div>

<!-- 成绩列表 -->
<div class="card">
    <div class="card-head">
        <div>
            <h2><span class="dot"></span>成绩列表</h2>
            <div class="card-sub">支持按学号 / 姓名 / 科目检索，并可按成绩或录入时间排序</div>
        </div>
        <div class="head-actions">
            <a class="btn btn-outline btn-sm" href="${pageContext.request.contextPath}/export">⬇ 导出 Excel</a>
        </div>
    </div>

    <div class="toolbar">
        <div class="search">
            <span>🔍</span>
            <input type="text" id="keyword" placeholder="搜索学号、姓名或科目…" autocomplete="off">
        </div>
        <select id="subjectFilter">
            <option value="">全部科目</option>
            <c:forEach var="sub" items="${subjects}">
                <option value="${sub}">${sub}</option>
            </c:forEach>
        </select>
        <select id="sortBy">
            <option value="time">录入时间（新→旧）</option>
            <option value="scoreDesc">成绩（高→低）</option>
            <option value="scoreAsc">成绩（低→高）</option>
            <option value="studentId">学号（升序）</option>
        </select>
        <button type="button" class="btn btn-ghost btn-sm" id="resetFilter">重置筛选</button>
        <span class="count">显示 <b id="visibleCount">0</b> / ${summaryCount} 条</span>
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
                    <th>操作</th>
                </tr>
            </thead>
            <tbody id="scoreBody">
                <c:forEach var="s" items="${scoreList}">
                    <tr data-id="${s.id}"
                        data-student-id="${s.studentId}"
                        data-name="${s.studentName}"
                        data-subject="${s.subject}"
                        data-score="${s.score}"
                        data-time="${s.inputTime}">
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
                        <td class="actions">
                            <button type="button" class="btn btn-sm btn-ghost"
                                    onclick="editRow(this)"
                                    data-student-id="${s.studentId}"
                                    data-name="${s.studentName}"
                                    data-subject="${s.subject}"
                                    data-score="${s.score}">编辑</button>
                            <form action="${pageContext.request.contextPath}/teacher" method="post"
                                  onsubmit="return confirm('确认删除这条成绩记录？');">
                                <input type="hidden" name="action" value="delete">
                                <input type="hidden" name="id" value="${s.id}">
                                <input type="hidden" name="_csrf" value="${csrfToken}">
                                <button type="submit" class="btn btn-sm btn-danger">删除</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                <tr id="emptyRow" style="display:none;">
                    <td colspan="7">
                        <div class="empty">
                            <span class="emoji">🔍</span>
                            <p id="emptyText">没有符合条件的记录</p>
                        </div>
                    </td>
                </tr>
            </tbody>
        </table>
    </div>

    <c:if test="${empty scoreList}">
        <div class="empty">
            <span class="emoji">📋</span>
            <p>还没有任何成绩数据，先在上方表单录入第一条吧</p>
        </div>
    </c:if>
</div>

<script>
    // ===== 列表检索 / 筛选 / 排序 =====
    var tbody = document.getElementById('scoreBody');
    var rows = Array.prototype.slice.call(tbody.querySelectorAll('tr[data-id]'));
    var keyword = document.getElementById('keyword');
    var subjectFilter = document.getElementById('subjectFilter');
    var sortBy = document.getElementById('sortBy');
    var visibleCount = document.getElementById('visibleCount');
    var emptyRow = document.getElementById('emptyRow');
    var emptyText = document.getElementById('emptyText');

    function valueOf(row, key) { return row.getAttribute('data-' + key) || ''; }

    function applyFilter() {
        var kw = keyword.value.trim().toLowerCase();
        var subject = subjectFilter.value;
        var visible = 0;
        rows.forEach(function (row) {
            var text = (valueOf(row, 'student-id') + ' ' + valueOf(row, 'name') + ' ' + valueOf(row, 'subject')).toLowerCase();
            var matchKw = !kw || text.indexOf(kw) > -1;
            var matchSubject = !subject || valueOf(row, 'subject') === subject;
            var show = matchKw && matchSubject;
            row.style.display = show ? '' : 'none';
            if (show) visible++;
        });
        visibleCount.textContent = visible;
        if (rows.length > 0) {
            emptyRow.style.display = visible === 0 ? '' : 'none';
            emptyText.textContent = '没有符合条件的记录，换个关键词试试';
        }
    }

    function applySort() {
        var mode = sortBy.value;
        var sorted = rows.slice().sort(function (a, b) {
            if (mode === 'scoreDesc') return parseFloat(valueOf(b, 'score')) - parseFloat(valueOf(a, 'score'));
            if (mode === 'scoreAsc') return parseFloat(valueOf(a, 'score')) - parseFloat(valueOf(b, 'score'));
            if (mode === 'studentId') return valueOf(a, 'student-id').localeCompare(valueOf(b, 'student-id'));
            return String(valueOf(b, 'time')).localeCompare(String(valueOf(a, 'time')));
        });
        sorted.forEach(function (row) { tbody.insertBefore(row, emptyRow); });
    }

    keyword.addEventListener('input', applyFilter);
    subjectFilter.addEventListener('change', applyFilter);
    sortBy.addEventListener('change', function () { applySort(); applyFilter(); });
    document.getElementById('resetFilter').addEventListener('click', function () {
        keyword.value = '';
        subjectFilter.value = '';
        sortBy.value = 'time';
        applySort();
        applyFilter();
        keyword.focus();
    });
    applySort();
    applyFilter();

    // ===== 编辑回填 =====
    var formCard = document.getElementById('formCard');
    var formTitle = document.getElementById('formTitle');
    var cancelEdit = document.getElementById('cancelEdit');

    function editRow(btn) {
        document.getElementById('studentId').value = btn.getAttribute('data-student-id');
        document.getElementById('studentName').value = btn.getAttribute('data-name');
        document.getElementById('subject').value = btn.getAttribute('data-subject');
        document.getElementById('score').value = btn.getAttribute('data-score');
        formTitle.textContent = '编辑成绩';
        cancelEdit.style.display = 'inline-flex';
        formCard.scrollIntoView({ behavior: 'smooth', block: 'center' });
        document.getElementById('score').focus();
    }

    cancelEdit.addEventListener('click', function () {
        document.querySelector('#formCard form').reset();
        formTitle.textContent = '录入成绩';
        cancelEdit.style.display = 'none';
    });
</script>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
