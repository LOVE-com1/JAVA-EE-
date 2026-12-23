package com.grade.servlet;

import com.grade.dao.AuditDAO;
import com.grade.dao.ScoreDAO;
import com.grade.model.Score;
import com.grade.util.AuthUtil;
import com.grade.util.CsrfUtil;
import com.grade.util.Validation;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 教师端：页面渲染（GET）与录入 / 删除（POST）
 *
 * 业务规则：
 *   - 同一学生同一科目只有一条记录，重复提交走 "INSERT ... ON DUPLICATE KEY UPDATE"（单语句原子操作）
 *   - 学号、姓名、科目、成绩先过 Validation 统一校验，错误提示直接回到页面
 *   - 录入与删除都写审计日志，成功/失败都留痕
 */
@WebServlet(name = "TeacherServlet", urlPatterns = "/teacher")
public class TeacherServlet extends HttpServlet {

    private final ScoreDAO dao = new ScoreDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    /** 渲染教师端页面：加载成绩列表、科目下拉、班级概览 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        req.setAttribute("scoreList", dao.findAll());
        req.setAttribute("subjects", dao.findAllSubjects());
        req.setAttribute("summaryCount", dao.countAll());
        req.setAttribute("classAvg", dao.classAverage());
        req.setAttribute("classPassRate", dao.classPassRate());
        req.setAttribute("maxScore", dao.highestScore());
        req.setAttribute("minScore", dao.lowestScore());
        // CSRF 令牌：录入与删除表单都要带上
        req.setAttribute("csrfToken", CsrfUtil.token(req));

        req.getRequestDispatcher("/teacher.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        String action = req.getParameter("action");
        String actor = String.valueOf(req.getSession().getAttribute(AuthUtil.SESSION_USER));

        if ("delete".equals(action)) {
            delete(req, actor);
        } else {
            save(req, actor);
        }
        // 重定向回教师页面（PRG 模式，避免刷新导致重复提交）
        resp.sendRedirect(req.getContextPath() + "/teacher");
    }

    /** 删除一条成绩 */
    private void delete(HttpServletRequest req, String actor) {
        String rawId = req.getParameter("id");
        int id;
        try {
            id = Integer.parseInt(rawId == null ? "" : rawId.trim());
            if (id <= 0) {
                throw new NumberFormatException("非正整数");
            }
        } catch (NumberFormatException e) {
            flash(req, "danger", "删除失败：记录编号不正确。");
            auditDAO.record(actor, AuthUtil.ROLE_TEACHER, "删除失败", "记录编号非法：" + rawId, ipOf(req));
            return;
        }

        List<Score> all = dao.findAll();
        Score target = null;
        for (Score s : all) {
            if (s.getId() == id) {
                target = s;
                break;
            }
        }
        if (target == null) {
            flash(req, "danger", "删除失败：记录不存在或已被删除。");
            auditDAO.record(actor, AuthUtil.ROLE_TEACHER, "删除失败", "记录不存在：id=" + id, ipOf(req));
            return;
        }

        if (dao.delete(id)) {
            String detail = target.getStudentName() + " · " + target.getSubject() + " · " + target.getScore() + " 分";
            flash(req, "success", "删除成功：" + detail);
            auditDAO.record(actor, AuthUtil.ROLE_TEACHER, "删除成绩", detail, ipOf(req));
        } else {
            flash(req, "danger", "删除失败，请检查数据库连接后重试。");
            auditDAO.record(actor, AuthUtil.ROLE_TEACHER, "删除失败", "数据库执行未生效：id=" + id, ipOf(req));
        }
    }

    /** 录入 / 更新成绩 */
    private void save(HttpServletRequest req, String actor) {
        String studentId = trim(req.getParameter("studentId"));
        String studentName = trim(req.getParameter("studentName"));
        String subject = trim(req.getParameter("subject"));
        String scoreText = trim(req.getParameter("score"));

        String error = Validation.checkStudentId(studentId);
        if (error == null) {
            error = Validation.checkName(studentName);
        }
        if (error == null) {
            error = Validation.checkSubject(subject);
        }
        if (error == null) {
            error = Validation.checkScore(scoreText);
        }
        if (error != null) {
            flash(req, "danger", error);
            auditDAO.record(actor, AuthUtil.ROLE_TEACHER, "录入失败", error, ipOf(req));
            return;
        }

        double score = Double.parseDouble(scoreText);
        Score s = new Score(studentId, studentName, subject, score);
        if (dao.saveOrUpdate(s)) {
            String detail = studentId + " " + studentName + " · " + subject + " · " + score;
            flash(req, "success", "成绩保存成功：" + detail);
            auditDAO.record(actor, AuthUtil.ROLE_TEACHER, "保存成绩", detail, ipOf(req));
        } else {
            flash(req, "danger", "保存失败，请检查数据库连接后重试。");
            auditDAO.record(actor, AuthUtil.ROLE_TEACHER, "保存失败", studentId + " " + subject, ipOf(req));
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String ipOf(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    /** 一次性提示消息：内容 + 类型（success / danger） */
    private static void flash(HttpServletRequest req, String type, String msg) {
        req.getSession().setAttribute("msg", msg);
        req.getSession().setAttribute("msgType", type);
    }
}
