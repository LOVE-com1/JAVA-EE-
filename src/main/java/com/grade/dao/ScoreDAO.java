package com.grade.dao;

import com.grade.model.Score;
import com.grade.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据访问层：成绩的增删改查与统计
 */
public class ScoreDAO {

    /**
     * 插入一条成绩；若同一学生同一科目已存在则更新分数。
     *
     * 使用 "INSERT ... ON DUPLICATE KEY UPDATE" 单语句完成「查重 + 写入」，
     * 依赖唯一索引 uk_student_subject 保证同一学生同一科目只有一条记录：
     *   - 单条语句在 InnoDB 中原子执行，不会出现两个请求都判定“不存在”后插入两条的情况
     *   - 相比「先 SELECT 再 INSERT/UPDATE」少一次往返，也避免了自己管理事务
     */
    public boolean saveOrUpdate(Score s) {
        String upsert = "INSERT INTO score(student_id, student_name, subject, score, input_time)"
                + " VALUES(?,?,?,?,NOW())"
                + " ON DUPLICATE KEY UPDATE score=VALUES(score),"
                + " student_name=VALUES(student_name), input_time=VALUES(input_time)";

        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(upsert);
            ps.setString(1, s.getStudentId());
            ps.setString(2, s.getStudentName());
            ps.setString(3, s.getSubject());
            ps.setDouble(4, s.getScore());
            // 影响行数：新增为 1，更新为 2（值未变）或 0，都视为成功
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 查询所有成绩 */
    public List<Score> findAll() {
        List<Score> list = new ArrayList<>();
        String sql = "SELECT * FROM score ORDER BY input_time DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /**
     * 分页查询全部成绩（导出分批读取用，避免大结果集一次性加载到内存）。
     *
     * @param offset 跳过的条数（LIMIT 偏移）
     * @param limit  每页条数
     */
    public List<Score> findPage(int offset, int limit) {
        List<Score> list = new ArrayList<>();
        String sql = "SELECT * FROM score ORDER BY id LIMIT ? OFFSET ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 按学号分页查询（学生成绩单导出同样分批读取） */
    public List<Score> findPageByStudentId(String studentId, int offset, int limit) {
        List<Score> list = new ArrayList<>();
        String sql = "SELECT * FROM score WHERE student_id=? ORDER BY subject LIMIT ? OFFSET ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentId);
            ps.setInt(2, limit);
            ps.setInt(3, offset);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 按学号查询（学生端） */
    public List<Score> findByStudentId(String studentId) {
        List<Score> list = new ArrayList<>();
        String sql = "SELECT * FROM score WHERE student_id=? ORDER BY subject";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentId);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 判断学号是否存在 */
    public boolean existsStudent(String studentId) {
        String sql = "SELECT 1 FROM score WHERE student_id=? LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentId);
            rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 删除一条 */
    public boolean delete(int id) {
        String sql = "DELETE FROM score WHERE id=?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 班级总平均分（保留两位小数） */
    public double classAverage() {
        String sql = "SELECT AVG(score) FROM score";
        double raw = avg(sql);
        return Math.round(raw * 100.0) / 100.0;
    }

    /** 某科目平均分（保留两位小数） */
    public double subjectAverage(String subject) {
        String sql = "SELECT AVG(score) FROM score WHERE subject=?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, subject);
            rs = ps.executeQuery();
            if (rs.next()) {
                double raw = rs.getDouble(1);
                return Math.round(raw * 100.0) / 100.0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /** 班级总及格率（百分比，保留两位小数） */
    public double classPassRate() {
        String sql = "SELECT COUNT(*) total, SUM(CASE WHEN score>=60 THEN 1 ELSE 0 END) pass FROM score";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                int total = rs.getInt("total");
                int pass = rs.getInt("pass");
                double raw = total == 0 ? 0 : (pass * 100.0 / total);
                return Math.round(raw * 100.0) / 100.0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /** 某科目及格率（百分比，保留两位小数） */
    public double subjectPassRate(String subject) {
        String sql = "SELECT COUNT(*) total, SUM(CASE WHEN score>=60 THEN 1 ELSE 0 END) pass FROM score WHERE subject=?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, subject);
            rs = ps.executeQuery();
            if (rs.next()) {
                int total = rs.getInt("total");
                int pass = rs.getInt("pass");
                double raw = total == 0 ? 0 : (pass * 100.0 / total);
                return Math.round(raw * 100.0) / 100.0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /** 获取所有科目列表 */
    public List<String> findAllSubjects() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT subject FROM score ORDER BY subject";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) list.add(rs.getString("subject"));
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 学生个人平均分（保留两位小数） */
    public double studentAverage(String studentId) {
        String sql = "SELECT AVG(score) FROM score WHERE student_id=?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentId);
            rs = ps.executeQuery();
            if (rs.next()) {
                double raw = rs.getDouble(1);
                return Math.round(raw * 100.0) / 100.0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /** 学生个人及格率（百分比，保留两位小数） */
    public double studentPassRate(String studentId) {
        String sql = "SELECT COUNT(*) total, SUM(CASE WHEN score>=60 THEN 1 ELSE 0 END) pass FROM score WHERE student_id=?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, studentId);
            rs = ps.executeQuery();
            if (rs.next()) {
                int total = rs.getInt("total");
                int pass = rs.getInt("pass");
                double raw = total == 0 ? 0 : (pass * 100.0 / total);
                return Math.round(raw * 100.0) / 100.0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /** 统计概览：返回各科目的平均分与及格率（均已保留两位小数） */
    public List<Map<String, Object>> subjectStat() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT subject," +
                " COUNT(*) cnt," +
                " AVG(score) avg_score," +
                " SUM(CASE WHEN score>=60 THEN 1 ELSE 0 END) pass_cnt" +
                " FROM score GROUP BY subject ORDER BY subject";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("subject", rs.getString("subject"));
                m.put("count", rs.getInt("cnt"));
                double rawAvg = rs.getDouble("avg_score");
                m.put("avg", Math.round(rawAvg * 100.0) / 100.0);
                int cnt = rs.getInt("cnt");
                int pass = rs.getInt("pass_cnt");
                double rawPass = cnt == 0 ? 0 : (pass * 100.0 / cnt);
                m.put("passRate", Math.round(rawPass * 100.0) / 100.0);
                list.add(m);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 成绩记录总条数 */
    public int countAll() {
        return countBySql("SELECT COUNT(*) FROM score");
    }

    /** 学生人数（按学号去重） */
    public int studentCount() {
        return countBySql("SELECT COUNT(DISTINCT student_id) FROM score");
    }

    /** 最高分 */
    public double highestScore() {
        return singleValue("SELECT MAX(score) FROM score");
    }

    /** 最低分 */
    public double lowestScore() {
        return singleValue("SELECT MIN(score) FROM score");
    }

    /** 优秀率（>=90 分，百分比，保留两位小数） */
    public double classExcellentRate() {
        String sql = "SELECT COUNT(*) total, SUM(CASE WHEN score>=90 THEN 1 ELSE 0 END) excellent FROM score";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                int total = rs.getInt("total");
                int excellent = rs.getInt("excellent");
                double raw = total == 0 ? 0 : (excellent * 100.0 / total);
                return Math.round(raw * 100.0) / 100.0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /**
     * 分数段分布：优秀 / 良好 / 中等 / 及格 / 不及格
     * 每项包含 label（区间文字）、count（条数）、css（前端配色类名）
     */
    public List<Map<String, Object>> scoreDistribution() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT" +
                " SUM(CASE WHEN score>=90 THEN 1 ELSE 0 END) a," +
                " SUM(CASE WHEN score>=80 AND score<90 THEN 1 ELSE 0 END) b," +
                " SUM(CASE WHEN score>=70 AND score<80 THEN 1 ELSE 0 END) c," +
                " SUM(CASE WHEN score>=60 AND score<70 THEN 1 ELSE 0 END) d," +
                " SUM(CASE WHEN score<60 THEN 1 ELSE 0 END) e" +
                " FROM score";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                list.add(bucket("优秀（90-100）", rs.getInt("a"), "a"));
                list.add(bucket("良好（80-89）", rs.getInt("b"), "b"));
                list.add(bucket("中等（70-79）", rs.getInt("c"), "c"));
                list.add(bucket("及格（60-69）", rs.getInt("d"), "d"));
                list.add(bucket("不及格（60 以下）", rs.getInt("e"), "e"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 学生排名：按平均分倒序，取前 limit 名 */
    public List<Map<String, Object>> studentRanking(int limit) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT student_id, student_name, COUNT(*) cnt, AVG(score) avg_score" +
                " FROM score GROUP BY student_id, student_name" +
                " ORDER BY avg_score DESC, student_id ASC LIMIT ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, limit);
            rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("studentId", rs.getString("student_id"));
                m.put("studentName", rs.getString("student_name"));
                m.put("count", rs.getInt("cnt"));
                m.put("avg", Math.round(rs.getDouble("avg_score") * 100.0) / 100.0);
                list.add(m);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 各科班级平均分（科目 -> 平均分），供学生端按科目对比 */
    public Map<String, Double> subjectAverageMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        String sql = "SELECT subject, AVG(score) avg_score FROM score GROUP BY subject";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                map.put(rs.getString("subject"), Math.round(rs.getDouble("avg_score") * 100.0) / 100.0);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return map;
    }

    private Map<String, Object> bucket(String label, int count, String css) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("label", label);
        m.put("count", count);
        m.put("css", css);
        return m;
    }

    private int countBySql(String sql) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    private double singleValue(String sql) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                double v = rs.getDouble(1);
                return Math.round(v * 100.0) / 100.0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    private Score mapRow(ResultSet rs) throws SQLException {
        Score s = new Score();
        s.setId(rs.getInt("id"));
        s.setStudentId(rs.getString("student_id"));
        s.setStudentName(rs.getString("student_name"));
        s.setSubject(rs.getString("subject"));
        s.setScore(rs.getDouble("score"));
        s.setInputTime(rs.getString("input_time"));
        return s;
    }

    private double avg(String sql) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }
}