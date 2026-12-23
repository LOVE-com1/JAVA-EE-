package com.grade.dao;

import com.grade.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 操作日志（审计）数据访问层。
 *
 * 记录谁在什么时间、从哪个 IP、做了什么操作。写入失败不影响主业务，
 * 只打印到服务器日志，保证成绩录入等核心功能的可用性。
 */
public class AuditDAO {

    /** 写一条操作日志 */
    public void record(String actor, String role, String action, String detail, String ip) {
        String sql = "INSERT INTO audit_log(actor, role, action, detail, ip) VALUES(?,?,?,?,?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, cut(actor, 50));
            ps.setString(2, cut(role, 20));
            ps.setString(3, cut(action, 50));
            ps.setString(4, cut(detail, 255));
            ps.setString(5, cut(ip, 50));
            ps.executeUpdate();
        } catch (SQLException e) {
            // 审计表不存在或数据库异常时不阻断业务，仅记录到服务器日志
            System.err.println("[audit] 写操作日志失败：" + e.getMessage());
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 最近的日志，按时间倒序 */
    public List<Map<String, Object>> findRecent(int limit) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT id, actor, role, action, detail, ip, created_at" +
                " FROM audit_log ORDER BY id DESC LIMIT ?";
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
                m.put("id", rs.getInt("id"));
                m.put("actor", rs.getString("actor"));
                m.put("role", rs.getString("role"));
                m.put("action", rs.getString("action"));
                m.put("detail", rs.getString("detail"));
                m.put("ip", rs.getString("ip"));
                m.put("createdAt", rs.getString("created_at"));
                list.add(m);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 日志总条数 */
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM audit_log";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    private static String cut(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
