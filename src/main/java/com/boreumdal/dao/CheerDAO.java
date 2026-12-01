package com.boreumdal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.boreumdal.util.DBUtil;

public class CheerDAO {

    /** 글의 응원 시각 목록 (점수·단계 리플레이 계산용) */
    public List<LocalDateTime> findTimes(long postId) throws SQLException {
        try (Connection c = DBUtil.getConnection()) {
            return findTimes(c, postId);
        }
    }

    public List<LocalDateTime> findTimes(Connection c, long postId) throws SQLException {
        String sql = "SELECT created_at FROM cheers WHERE post_id = ? ORDER BY created_at";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, postId);
            List<LocalDateTime> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(rs.getTimestamp(1).toLocalDateTime());
            }
            return list;
        }
    }

    /** 여러 글의 응원 시각을 한 번에 읽는다 (피드에서 글마다 따로 조회하지 않도록) */
    public java.util.Map<Long, List<LocalDateTime>> findTimesByPosts(List<Long> postIds) throws SQLException {
        java.util.Map<Long, List<LocalDateTime>> map = new java.util.HashMap<>();
        if (postIds.isEmpty()) return map;
        String marks = String.join(",", java.util.Collections.nCopies(postIds.size(), "?"));
        String sql = "SELECT post_id, created_at FROM cheers WHERE post_id IN (" + marks + ")";
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < postIds.size(); i++) ps.setLong(i + 1, postIds.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(rs.getTimestamp(2).toLocalDateTime());
                }
            }
        }
        return map;
    }

    public boolean exists(long postId, long memberId) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM cheers WHERE post_id = ? AND member_id = ?")) {
            ps.setLong(1, postId);
            ps.setLong(2, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** 응원 저장. 같은 사람이 두 번 하면 UNIQUE(post_id, member_id) 위반 예외가 난다. */
    public void insert(Connection c, long postId, long memberId, LocalDateTime at) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO cheers (post_id, member_id, created_at) VALUES (?, ?, ?)")) {
            ps.setLong(1, postId);
            ps.setLong(2, memberId);
            ps.setTimestamp(3, java.sql.Timestamp.valueOf(at));
            ps.executeUpdate();
        }
    }

    /** DB 시각 (시간 기준을 DB 하나로 통일) */
    public LocalDateTime now() throws SQLException {
        try (Connection c = DBUtil.getConnection()) {
            return now(c);
        }
    }

    public LocalDateTime now(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT NOW()");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getTimestamp(1).toLocalDateTime();
        }
    }

    /** 홈: 내가 since 이후 보낸 응원 수 */
    public int countSentSince(long memberId, LocalDateTime since) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM cheers WHERE member_id = ? AND created_at >= ?")) {
            ps.setLong(1, memberId);
            ps.setTimestamp(2, java.sql.Timestamp.valueOf(since));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** 홈: 글 목록 중 내가 이미 응원한 글 번호 */
    public java.util.Set<Long> cheeredAmong(long memberId, List<Long> postIds) throws SQLException {
        java.util.Set<Long> result = new java.util.HashSet<>();
        if (postIds.isEmpty()) return result;
        String marks = String.join(",", java.util.Collections.nCopies(postIds.size(), "?"));
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT post_id FROM cheers WHERE member_id = ? AND post_id IN (" + marks + ")")) {
            ps.setLong(1, memberId);
            for (int i = 0; i < postIds.size(); i++) ps.setLong(i + 2, postIds.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(rs.getLong(1));
            }
        }
        return result;
    }

    /** 이달의 달 「함께한 마음」: since 이후 [응원을 보낸 회원 수, 응원을 받은 글 수] */
    public int[] countActivitySince(LocalDateTime since) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(DISTINCT ch.member_id), COUNT(DISTINCT ch.post_id) FROM cheers ch "
                     + "JOIN posts p ON p.id = ch.post_id WHERE p.deleted_at IS NULL AND ch.created_at >= ?")) {
            ps.setTimestamp(1, java.sql.Timestamp.valueOf(since));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new int[] {rs.getInt(1), rs.getInt(2)};
            }
        }
    }
}
