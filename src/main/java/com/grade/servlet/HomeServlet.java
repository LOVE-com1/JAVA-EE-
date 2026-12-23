package com.grade.servlet;

import com.grade.dao.ScoreDAO;
import com.grade.model.Score;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 首页看板：把统计数据统一在 Servlet 里组装，JSP 只负责展示。
 * index.jsp 只做一次转发，避免在 JSP 里直接写 Java 代码。
 */
@WebServlet(name = "HomeServlet", urlPatterns = "/home")
public class HomeServlet extends HttpServlet {

    /** 首页最近录入显示条数 */
    private static final int RECENT_LIMIT = 6;

    private final ScoreDAO dao = new ScoreDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        List<Score> all = dao.findAll();

        // 首页只展示整体概况与最近录入；各科对比、分数段、排名统一放在统计报表页，避免两页内容重复
        req.setAttribute("totalCount", all.size());
        req.setAttribute("studentCount", dao.studentCount());
        req.setAttribute("classAvg", dao.classAverage());
        req.setAttribute("classPassRate", dao.classPassRate());
        req.setAttribute("classExcellentRate", dao.classExcellentRate());
        req.setAttribute("recentList", all.size() > RECENT_LIMIT ? all.subList(0, RECENT_LIMIT) : all);

        req.setAttribute("activeNav", "home");
        req.setAttribute("pageTitle", "首页");
        req.getRequestDispatcher("/home.jsp").forward(req, resp);
    }
}
