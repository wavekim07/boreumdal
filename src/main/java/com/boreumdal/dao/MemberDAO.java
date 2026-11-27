package com.boreumdal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.boreumdal.model.Member;
import com.boreumdal.util.DBUtil;

public class MemberDAO {

    private static final String SELECT =
        "SELECT m.id, m.user_id, m.password_hash, m.nickname, m.region_code, m.region_updated_at, m.created_at, "
        + "CONCAT(r.sido, ' ', r.sigungu, ' ', r.dong) AS region_name "
        + "FROM members m LEFT JOIN regions r ON r.region_code = m.region_code ";

    public boolean existsUserId(String userId) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM members WHERE user_id = ?")) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** 가입. passwordHash 는 이미 해시된 값. @return 새 회원 id */
    public long insert(String userId, String passwordHash, String nickname) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO members (user_id, password_hash, nickname) VALUES (?, ?, ?)",
                 Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, userId);
            ps.setString(2, passwordHash);
            ps.setString(3, nickname);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    public Member findByUserId(String userId) throws SQLException {
        return findOne(SELECT + "WHERE m.user_id = ?", userId);
    }

    public Member findById(long id) throws SQLException {
        return findOne(SELECT + "WHERE m.id = ?", id);
    }

    public void updateRegion(long memberId, String regionCode) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE members SET region_code = ?, region_updated_at = NOW() WHERE id = ?")) {
            ps.setString(1, regionCode);
            ps.setLong(2, memberId);
            ps.executeUpdate();
        }
    }

    /** 응원 자격 확인용: 세션 값이 아니라 DB의 현재 동네·동네 정한 시각을 읽는다 */
    public Member findRegionInfo(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT region_code, region_updated_at FROM members WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Member m = new Member();
                m.setId(id);
                m.setRegionCode(rs.getString(1));
                java.sql.Timestamp t = rs.getTimestamp(2);
                m.setRegionUpdatedAt(t == null ? null : t.toLocalDateTime());
                return m;
            }
        }
    }

    private Member findOne(String sql, Object param) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Member m = new Member();
                m.setId(rs.getLong("id"));
                m.setUserId(rs.getString("user_id"));
                m.setPasswordHash(rs.getString("password_hash"));
                m.setNickname(rs.getString("nickname"));
                m.setRegionCode(rs.getString("region_code"));
                m.setRegionName(rs.getString("region_name"));
                java.sql.Timestamp ru = rs.getTimestamp("region_updated_at");
                m.setRegionUpdatedAt(ru == null ? null : ru.toLocalDateTime());
                m.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                return m;
            }
        }
    }
}
