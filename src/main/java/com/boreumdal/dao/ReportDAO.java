package com.boreumdal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.boreumdal.util.DBUtil;

public class ReportDAO {

    /** 한 사람 한 글에 한 번 (UNIQUE uq_reports_once). 중복이면 SQLIntegrityConstraintViolationException */
    public void insert(Connection c, long postId, long reporterId, String reason) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO reports (post_id, reporter_id, reason) VALUES (?, ?, ?)")) {
            ps.setLong(1, postId);
            ps.setLong(2, reporterId);
            ps.setString(3, reason);
            ps.executeUpdate();
        }
    }

    public int count(Connection c, long postId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM reports WHERE post_id = ?")) {
            ps.setLong(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public boolean exists(long postId, long reporterId) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM reports WHERE post_id = ? AND reporter_id = ?")) {
            ps.setLong(1, postId);
            ps.setLong(2, reporterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
