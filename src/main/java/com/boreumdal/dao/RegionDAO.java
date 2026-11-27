package com.boreumdal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import com.boreumdal.model.CollectedRegion;
import com.boreumdal.model.Region;
import com.boreumdal.util.DBUtil;

public class RegionDAO {

    private static final String UPSERT_REGION =
        "INSERT INTO regions (region_code, sido, sigungu, dong, x_coor, y_coor, source, collected_at) "
        + "VALUES (?, ?, ?, ?, ?, ?, 'SGIS addr/stage', ?) "
        + "ON DUPLICATE KEY UPDATE sido = VALUES(sido), sigungu = VALUES(sigungu), dong = VALUES(dong), "
        + "x_coor = VALUES(x_coor), y_coor = VALUES(y_coor), collected_at = VALUES(collected_at)";

    private static final String UPSERT_POPULATION =
        "INSERT INTO region_population (region_code, population, base_date, source_name, collected_at) "
        + "VALUES (?, ?, ?, 'SGIS 주민등록인구', ?) "
        + "ON DUPLICATE KEY UPDATE population = VALUES(population), collected_at = VALUES(collected_at)";

    /**
     * 수집 결과를 한 트랜잭션으로 저장한다. 다시 실행해도 중복되지 않고 값만 갱신된다.
     * 인구가 없는 지역은 regions 에만 들어가고 region_population 에는 들어가지 않는다.
     * @return 저장한 인구 행 수
     */
    public int saveAll(List<CollectedRegion> regions, int baseYear) throws SQLException {
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        int popRows = 0;
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement r = conn.prepareStatement(UPSERT_REGION);
                 PreparedStatement p = conn.prepareStatement(UPSERT_POPULATION)) {
                for (CollectedRegion c : regions) {
                    r.setString(1, c.regionCode());
                    r.setString(2, c.sido());
                    r.setString(3, c.sigungu());
                    r.setString(4, c.dong());
                    r.setDouble(5, c.xCoor());
                    r.setDouble(6, c.yCoor());
                    r.setTimestamp(7, now);
                    r.addBatch();
                    if (c.population() != null) {
                        p.setString(1, c.regionCode());
                        p.setInt(2, c.population());
                        p.setInt(3, baseYear);
                        p.setTimestamp(4, now);
                        p.addBatch();
                        popRows++;
                    }
                }
                r.executeBatch();   // regions 먼저 (region_population 이 FK로 참조)
                p.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
        return popRows;
    }

    private static final String SELECT_WITH_POP =
        "SELECT r.region_code, r.sido, r.sigungu, r.dong, r.x_coor, r.y_coor, p.population "
        + "FROM regions r JOIN region_population p ON p.region_code = r.region_code "
        + "AND p.base_date = (SELECT MAX(base_date) FROM region_population) ";

    /**
     * 내 동네 검색. 인구 자료가 있는 읍면동만(퍼짐 계산이 가능한 곳) 돌려준다.
     * 띄어쓰기로 나눈 낱말이 모두 "시도 시군구 읍면동" 안에 들어 있으면 찾는다. 예: "강남 역삼"
     */
    public List<Region> search(String keyword, int limit) throws SQLException {
        String[] words = keyword.trim().split("\\s+");
        StringBuilder sql = new StringBuilder(SELECT_WITH_POP + "WHERE 1 = 1");
        for (int i = 0; i < words.length; i++) {
            sql.append(" AND CONCAT(r.sido, ' ', r.sigungu, ' ', r.dong) LIKE ?");
        }
        sql.append(" ORDER BY r.sido, r.sigungu, r.dong LIMIT ?");
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            int idx = 1;
            for (String w : words) {
                ps.setString(idx++, "%" + escapeLike(w) + "%");
            }
            ps.setInt(idx, limit);
            List<Region> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        }
    }

    /** 퍼짐 계산용: 인구 자료가 있는 전국 읍면동 전체 (약 3,550곳) */
    public List<Region> findAllWithPopulation() throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_WITH_POP + "ORDER BY r.region_code");
             ResultSet rs = ps.executeQuery()) {
            List<Region> list = new ArrayList<>();
            while (rs.next()) list.add(map(rs));
            return list;
        }
    }

    /** 코드로 한 곳 찾기 (인구 자료가 있는 곳만). 없으면 null */
    public Region findWithPopulation(String regionCode) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_WITH_POP + "WHERE r.region_code = ?")) {
            ps.setString(1, regionCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private static Region map(ResultSet rs) throws SQLException {
        Region r = new Region();
        r.setRegionCode(rs.getString("region_code"));
        r.setSido(rs.getString("sido"));
        r.setSigungu(rs.getString("sigungu"));
        r.setDong(rs.getString("dong"));
        r.setXCoor(rs.getDouble("x_coor"));
        r.setYCoor(rs.getDouble("y_coor"));
        r.setPopulation(rs.getInt("population"));
        return r;
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
