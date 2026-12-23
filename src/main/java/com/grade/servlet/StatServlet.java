package com.grade.servlet;

import com.grade.dao.ScoreDAO;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 统计：班级平均分 / 及格率 / 优秀率 / 分数段分布 / 各科统计 / 学生排名
 */
@WebServlet(name = "StatServlet", urlPatterns = "/stat")
public class StatServlet extends HttpServlet {

    private final ScoreDAO dao = new ScoreDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        int totalCount = dao.countAll();
        req.setAttribute("totalCount", totalCount);
        req.setAttribute("studentCount", dao.studentCount());
        req.setAttribute("classAvg", dao.classAverage());
        req.setAttribute("classPassRate", dao.classPassRate());
        req.setAttribute("classExcellentRate", dao.classExcellentRate());
        req.setAttribute("maxScore", dao.highestScore());
        req.setAttribute("minScore", dao.lowestScore());

        // 分数段占比在后台算好并保留一位小数，避免页面上出现 23.076923076923077 这种长尾数字
        List<Map<String, Object>> distribution = dao.scoreDistribution();
        for (Map<String, Object> d : distribution) {
            int count = (Integer) d.get("count");
            double pct = totalCount == 0 ? 0 : Math.round(count * 1000.0 / totalCount) / 10.0;
            d.put("pct", pct);
        }
        req.setAttribute("distribution", distribution);

        List<Map<String, Object>> subjectStat = dao.subjectStat();
        req.setAttribute("subjectStat", subjectStat);
        req.setAttribute("ranking", dao.studentRanking(8));

        req.getRequestDispatcher("/stat.jsp").forward(req, resp);
    }
}
