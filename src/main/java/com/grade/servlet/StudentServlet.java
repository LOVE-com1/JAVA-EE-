package com.grade.servlet;

import com.grade.dao.ScoreDAO;
import com.grade.model.Score;
import com.grade.util.AuthUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 学生端：/student            显示查询页
 *          /student?studentId=… 查询某个学生的成绩单（GET 方式，链接可分享、可刷新）
 */
@WebServlet(name = "StudentServlet", urlPatterns = "/student")
public class StudentServlet extends HttpServlet {

    private final ScoreDAO dao = new ScoreDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String studentId = req.getParameter("studentId");
        studentId = studentId == null ? "" : studentId.trim();

        boolean isStudent = AuthUtil.ROLE_STUDENT.equals(
                req.getSession().getAttribute(AuthUtil.SESSION_ROLE));

        // 学生登录后固定查看自己的成绩，忽略地址栏里的学号，防止越权查看他人成绩
        if (isStudent) {
            Object self = req.getSession().getAttribute(AuthUtil.SESSION_STUDENT_ID);
            studentId = self == null ? "" : String.valueOf(self);
        }

        req.setAttribute("fromServlet", Boolean.TRUE);
        req.setAttribute("studentId", studentId);
        req.setAttribute("isStudent", isStudent);

        if (studentId.isEmpty()) {
            req.getRequestDispatcher("/student.jsp").forward(req, resp);
            return;
        }

        if (!dao.existsStudent(studentId)) {
            req.setAttribute("error", "学号「" + studentId + "」不存在，请检查后重新输入。");
            req.getRequestDispatcher("/student.jsp").forward(req, resp);
            return;
        }

        List<Score> list = dao.findByStudentId(studentId);
        double avg = dao.studentAverage(studentId);
        double passRate = dao.studentPassRate(studentId);
        double classAvg = dao.classAverage();

        String name = list.isEmpty() ? "" : list.get(0).getStudentName();

        // 最高分 / 最低分科目
        String bestSubject = "";
        String worstSubject = "";
        double bestScore = 0;
        double worstScore = 0;
        for (Score s : list) {
            double v = s.getScore() == null ? 0 : s.getScore();
            if (bestSubject.isEmpty() || v > bestScore) {
                bestScore = v;
                bestSubject = s.getSubject();
            }
            if (worstSubject.isEmpty() || v < worstScore) {
                worstScore = v;
                worstSubject = s.getSubject();
            }
        }

        req.setAttribute("studentName", name);
        req.setAttribute("scoreList", list);
        req.setAttribute("avg", avg);
        req.setAttribute("passRate", passRate);
        req.setAttribute("classAvg", classAvg);

        // 班级同科平均分与差值都在后台保留两位小数，避免页面上出现 13.200000000000003 这种浮点尾数
        Map<String, Double> rawAvgMap = dao.subjectAverageMap();
        Map<String, Double> subjectAvgMap = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : rawAvgMap.entrySet()) {
            subjectAvgMap.put(e.getKey(), round2(e.getValue()));
        }
        Map<String, Double> diffMap = new LinkedHashMap<>();
        for (Score s : list) {
            Double subjectAvg = subjectAvgMap.get(s.getSubject());
            if (subjectAvg != null) {
                double v = s.getScore() == null ? 0 : s.getScore();
                diffMap.put(s.getSubject(), round2(v - subjectAvg));
            }
        }
        req.setAttribute("subjectAvgMap", subjectAvgMap);
        req.setAttribute("diffMap", diffMap);

        req.setAttribute("bestSubject", bestSubject);
        req.setAttribute("bestScore", bestScore);
        req.setAttribute("worstSubject", worstSubject);
        req.setAttribute("worstScore", worstScore);

        req.getRequestDispatcher("/student.jsp").forward(req, resp);
    }

    /** 四舍五入保留两位小数 */
    private static double round2(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
