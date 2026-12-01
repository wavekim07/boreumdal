package com.boreumdal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.boreumdal.model.Comment;
import com.boreumdal.util.DBUtil;

public class CommentDAO {

    public long insert(long postId, long memberId, String content) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO comments (post_id, member_id, content) VALUES (?, ?, ?)",
                     PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, postId);
            ps.setLong(2, memberId);
            ps.setString(3, content);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    /** 한 글의 댓글 전체 (지운 것 포함, 오래된 순) */
    public List<Comment> findByPost(long postId) throws SQLException {
        List<Comment> list = new ArrayList<>();
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, post_id, member_id, content, deleted, created_at FROM comments WHERE post_id = ? ORDER BY id")) {
            ps.setLong(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public Comment findById(long id) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, post_id, member_id, content, deleted, created_at FROM comments WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** 내 댓글만 지운다 (지운 표시). 지운 줄 수를 돌려준다 */
    public int markDeleted(long id, long memberId) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE comments SET deleted = 1 WHERE id = ? AND member_id = ? AND deleted = 0")) {
            ps.setLong(1, id);
            ps.setLong(2, memberId);
            return ps.executeUpdate();
        }
    }

    /** 피드용: 글 번호별 (지우지 않은) 댓글 수 */
    public Map<Long, Integer> countByPosts(List<Long> postIds) throws SQLException {
        Map<Long, Integer> result = new HashMap<>();
        if (postIds.isEmpty()) return result;
        String marks = String.join(",", java.util.Collections.nCopies(postIds.size(), "?"));
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT post_id, COUNT(*) FROM comments WHERE deleted = 0 AND post_id IN (" + marks + ") GROUP BY post_id")) {
            for (int i = 0; i < postIds.size(); i++) ps.setLong(i + 1, postIds.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.put(rs.getLong(1), rs.getInt(2));
            }
        }
        return result;
    }

    private Comment map(ResultSet rs) throws SQLException {
        Comment m = new Comment();
        m.setId(rs.getLong("id"));
        m.setPostId(rs.getLong("post_id"));
        m.setMemberId(rs.getLong("member_id"));
        m.setContent(rs.getString("content"));
        m.setDeleted(rs.getBoolean("deleted"));
        m.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return m;
    }

    /** 이달의 달 「함께한 마음」: since 이후 남겨진(지우지 않은) 댓글 수 */
    public int countSince(java.time.LocalDateTime since) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM comments cm JOIN posts p ON p.id = cm.post_id "
                     + "WHERE cm.deleted = 0 AND p.deleted_at IS NULL AND cm.created_at >= ?")) {
            ps.setTimestamp(1, java.sql.Timestamp.valueOf(since));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
