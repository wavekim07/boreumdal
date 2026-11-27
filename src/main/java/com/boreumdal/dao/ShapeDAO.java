package com.boreumdal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.boreumdal.model.RegionShape;
import com.boreumdal.util.DBUtil;

/** 지도 경계(region_shapes). 수집기가 저장하고, 마음 지도가 읽는다. */
public class ShapeDAO {

    private static final String UPSERT =
        "INSERT INTO region_shapes (code, level, parent_code, name, center_x, center_y, point_count, svg_path, collected_at) "
        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
        + "ON DUPLICATE KEY UPDATE level = VALUES(level), parent_code = VALUES(parent_code), name = VALUES(name), "
        + "center_x = VALUES(center_x), center_y = VALUES(center_y), point_count = VALUES(point_count), "
        + "svg_path = VALUES(svg_path), collected_at = VALUES(collected_at)";

    /** 한 트랜잭션으로 저장. 다시 실행해도 중복되지 않고 값만 갱신된다. */
    public void saveAll(List<RegionShape> shapes) throws SQLException {
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        try (Connection c = DBUtil.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(UPSERT)) {
                int n = 0;
                for (RegionShape s : shapes) {
                    ps.setString(1, s.code());
                    ps.setInt(2, s.level());
                    ps.setString(3, s.parentCode());
                    ps.setString(4, s.name());
                    ps.setDouble(5, s.centerX());
                    ps.setDouble(6, s.centerY());
                    ps.setInt(7, s.pointCount());
                    ps.setString(8, s.svgPath());
                    ps.setTimestamp(9, now);
                    ps.addBatch();
                    if (++n % 200 == 0) ps.executeBatch();   // 경로 글자가 길어서 나눠 보냄
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public List<RegionShape> findByLevel(int level) throws SQLException {
        return find("WHERE level = ? ORDER BY code", level);
    }

    /** parentCode 바로 아래 경계들. 예: 강북구(11090) → 강북구의 동들 */
    public List<RegionShape> findChildren(String parentCode) throws SQLException {
        return find("WHERE parent_code = ? ORDER BY code", parentCode);
    }

    public RegionShape findByCode(String code) throws SQLException {
        List<RegionShape> l = find("WHERE code = ?", code);
        return l.isEmpty() ? null : l.get(0);
    }

    private List<RegionShape> find(String where, Object param) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT code, level, parent_code, name, center_x, center_y, point_count, svg_path FROM region_shapes " + where)) {
            ps.setObject(1, param);
            List<RegionShape> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new RegionShape(rs.getString(1), rs.getInt(2), rs.getString(3), rs.getString(4),
                            rs.getDouble(5), rs.getDouble(6), rs.getInt(7), rs.getString(8)));
                }
            }
            return list;
        }
    }
}
