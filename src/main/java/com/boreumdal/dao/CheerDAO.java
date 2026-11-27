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
        String sql = "SELECT created_at FROM cheers WHERE post_id = ? ORDER BY created_at";
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, postId);
            List<LocalDateTime> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(rs.getTimestamp(1).toLocalDateTime());
            }
            return list;
        }
    }

    /** DB 시각 (시간 기준을 DB 하나로 통일) */
    public LocalDateTime now() throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT NOW()");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getTimestamp(1).toLocalDateTime();
        }
    }
}
