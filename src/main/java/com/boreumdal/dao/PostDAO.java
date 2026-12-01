package com.boreumdal.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;

import com.boreumdal.model.Post;
import com.boreumdal.service.ReachCalculator;
import com.boreumdal.service.Thresholds;
import com.boreumdal.util.DBUtil;

/** 글 저장·조회. 글 작성은 여러 SQL을 한 트랜잭션으로 묶으므로 Connection을 받는 메서드를 쓴다. */
public class PostDAO {

    /** 글 INSERT. 진입 점수는 잠재 응원자 수를 센 뒤 updateSnapshot으로 채우므로 우선 최소값으로 넣는다. */
    public long insert(Connection c, long memberId, String originRegionCode, String content, Thresholds initial)
            throws SQLException {
        String sql = "INSERT INTO posts (member_id, origin_region_code, content, entry_half, entry_gibbous, entry_full) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, memberId);
            ps.setString(2, originRegionCode);
            ps.setString(3, content);
            ps.setDouble(4, initial.half());
            ps.setDouble(5, initial.gibbous());
            ps.setDouble(6, initial.full());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    public void insertReach(Connection c, long postId, List<ReachCalculator.Row> rows) throws SQLException {
        String sql = "INSERT INTO post_reach (post_id, region_code, reach_stage, rank_no, cumulative_population) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (ReachCalculator.Row r : rows) {
                ps.setLong(1, postId);
                ps.setString(2, r.regionCode());
                ps.setInt(3, r.reachStage());
                ps.setInt(4, r.rank());
                ps.setLong(5, r.cumulativePopulation());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /**
     * 단계별 잠재 응원자 수(누적). 작성자 제외, 글 작성 시각 이전에 동네를 정한 회원만.
     * @return [초승달 범위, 반달 범위, 차오르는 달 범위]
     */
    public int[] countAudience(Connection c, long postId) throws SQLException {
        String sql = "SELECT pr.reach_stage, COUNT(m.id) "
                + "FROM post_reach pr "
                + "JOIN posts p ON p.id = pr.post_id "
                + "JOIN members m ON m.region_code = pr.region_code "
                + "WHERE pr.post_id = ? AND m.id <> p.member_id AND m.region_updated_at <= p.created_at "
                + "GROUP BY pr.reach_stage";
        int[] byStage = new int[4];
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) byStage[rs.getInt(1)] = rs.getInt(2);
            }
        }
        return new int[] {byStage[1], byStage[1] + byStage[2], byStage[1] + byStage[2] + byStage[3]};
    }

    public void updateSnapshot(Connection c, long postId, int[] audience, Thresholds th) throws SQLException {
        String sql = "UPDATE posts SET audience_1 = ?, audience_2 = ?, audience_3 = ?, "
                + "entry_half = ?, entry_gibbous = ?, entry_full = ? WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, audience[0]);
            ps.setInt(2, audience[1]);
            ps.setInt(3, audience[2]);
            ps.setDouble(4, th.half());
            ps.setDouble(5, th.gibbous());
            ps.setDouble(6, th.full());
            ps.setLong(7, postId);
            ps.executeUpdate();
        }
    }

    /** 글 한 개 (삭제된 글 제외). 작성 동 이름 포함. 없으면 null */
    public Post findById(long id) throws SQLException {
        String sql = "SELECT p.*, CONCAT(r.sido, ' ', r.sigungu, ' ', r.dong) AS origin_name "
                + "FROM posts p JOIN regions r ON r.region_code = p.origin_region_code "
                + "WHERE p.id = ? AND p.deleted_at IS NULL";
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /**
     * 피드 후보: 현재 단계는 DB에 없으므로 SQL로는 "보일 수도 있는 글"까지만 고르고, Java에서 정확히 거른다.
     * - 내 동이 범위 안에 있고 (reach_stage <= 최고 도달 단계) 인 글
     * - 한 번이라도 보름달이 된 글 (전국)
     * - 내가 쓴 글
     * 삭제·숨김 글 제외. keyword가 있으면 내용 검색.
     */
    public List<Post> findFeedCandidates(long memberId, String regionCode, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT p.*, CONCAT(r.sido, ' ', r.sigungu, ' ', r.dong) AS origin_name, pr.reach_stage AS my_reach "
                + "FROM posts p JOIN regions r ON r.region_code = p.origin_region_code "
                + "LEFT JOIN post_reach pr ON pr.post_id = p.id AND pr.region_code = ? "
                + "WHERE p.deleted_at IS NULL AND p.hidden = FALSE "
                + "AND ((pr.reach_stage IS NOT NULL AND pr.reach_stage <= p.max_stage) OR p.max_stage = 4 OR p.member_id = ?)");
        boolean search = keyword != null && !keyword.isBlank();
        if (search) sql.append(" AND p.content LIKE ?");
        sql.append(" ORDER BY p.created_at DESC LIMIT 500");   // 과제 규모 상한 (보고서에 한계로 기록)
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            ps.setString(1, regionCode);
            ps.setLong(2, memberId);
            if (search) ps.setString(3, "%" + keyword.strip().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
            List<Post> list = new java.util.ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Post p = map(rs);
                    int reach = rs.getInt("my_reach");
                    p.setMyReachStage(rs.wasNull() ? 0 : reach);
                    list.add(p);
                }
            }
            return list;
        }
    }

    /** 응원 트랜잭션의 첫 조회: 글 행을 잠근다 (동시 응원 순서 보장). 없거나 삭제된 글이면 null */
    public Post lockForCheer(Connection c, long id) throws SQLException {
        String sql = "SELECT p.*, NULL AS origin_name FROM posts p WHERE p.id = ? AND p.deleted_at IS NULL FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** 신고 결과 반영. 한 번 켜진 확산 정지·숨김은 신고로 꺼지지 않는다 (OR) */
    public void applyReportFlags(Connection c, long id, boolean spreadBlocked, boolean hidden) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE posts SET spread_blocked = spread_blocked OR ?, hidden = hidden OR ? WHERE id = ?")) {
            ps.setBoolean(1, spreadBlocked);
            ps.setBoolean(2, hidden);
            ps.setLong(3, id);
            ps.executeUpdate();
        }
    }

    /** 최고 도달 단계는 줄어들지 않게 GREATEST로만 올린다 */
    public void raiseMaxStage(Connection c, long id, int level) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE posts SET max_stage = GREATEST(max_stage, ?) WHERE id = ?")) {
            ps.setInt(1, level);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    /** 내 동이 이 글의 범위에서 처음 보이는 단계. 범위 밖이면 0 (보름달이면 전국이라 따로 판단) */
    public int reachStageOf(long postId, String regionCode) throws SQLException {
        try (Connection c = DBUtil.getConnection()) {
            return reachStageOf(c, postId, regionCode);
        }
    }

    public int reachStageOf(Connection c, long postId, String regionCode) throws SQLException {
        if (regionCode == null) return 0;
        String sql = "SELECT reach_stage FROM post_reach WHERE post_id = ? AND region_code = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, postId);
            ps.setString(2, regionCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** 단계별 범위 요약: [단계][0] = 누적 동 수, [단계][1] = 누적 인구 (1~3단계) */
    public long[][] reachSummary(long postId) throws SQLException {
        String sql = "SELECT reach_stage, COUNT(*), MAX(cumulative_population) FROM post_reach "
                + "WHERE post_id = ? GROUP BY reach_stage";
        long[][] s = new long[4][2];
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int st = rs.getInt(1);
                    s[st][0] = rs.getLong(2);
                    s[st][1] = rs.getLong(3);
                }
            }
        }
        for (int st = 2; st <= 3; st++) s[st][0] += s[st - 1][0];   // 동 수를 누적으로
        return s;
    }

    /**
     * 기간 안에 쓰인 글 (삭제·숨김 제외). 마음 지도·이달의 달·보관함 집계용.
     * @param memberId 0보다 크면 그 회원의 글만
     */
    public List<Post> findCreatedBetween(java.time.LocalDateTime from, java.time.LocalDateTime to, long memberId) throws SQLException {
        String sql = "SELECT p.*, CONCAT(r.sido, ' ', r.sigungu, ' ', r.dong) AS origin_name "
                + "FROM posts p JOIN regions r ON r.region_code = p.origin_region_code "
                + "WHERE p.deleted_at IS NULL AND p.created_at >= ? AND p.created_at < ? "
                + (memberId > 0 ? "AND p.member_id = ? " : "AND p.hidden = FALSE ")
                + "ORDER BY p.created_at DESC LIMIT 2000";   // 과제 규모 상한
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(from));
            ps.setTimestamp(2, Timestamp.valueOf(to));
            if (memberId > 0) ps.setLong(3, memberId);
            List<Post> list = new java.util.ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        }
    }

    /** 한 글이 보이는 동과 그 동이 처음 보이는 단계 (동네 지도에서 내 글 퍼짐 표시용) */
    public java.util.Map<String, Integer> reachMap(long postId) throws SQLException {
        java.util.Map<String, Integer> m = new java.util.HashMap<>();
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT region_code, reach_stage FROM post_reach WHERE post_id = ?")) {
            ps.setLong(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) m.put(rs.getString(1), rs.getInt(2));
            }
        }
        return m;
    }

    /** 여러 글 중에서 regionCode 동이 범위에 든 글과 그 동이 처음 보이는 단계 */
    public java.util.Map<Long, Integer> reachOfRegion(List<Long> postIds, String regionCode) throws SQLException {
        java.util.Map<Long, Integer> m = new java.util.HashMap<>();
        if (postIds.isEmpty()) return m;
        String marks = String.join(",", java.util.Collections.nCopies(postIds.size(), "?"));
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT post_id, reach_stage FROM post_reach WHERE region_code = ? AND post_id IN (" + marks + ")")) {
            ps.setString(1, regionCode);
            for (int i = 0; i < postIds.size(); i++) ps.setLong(i + 2, postIds.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) m.put(rs.getLong(1), rs.getInt(2));
            }
        }
        return m;
    }

    /** 보관함 알림: 내가 마지막으로 보관함을 본 뒤 더 높이 차오른 내 글 수 */
    public int countRisenUnseen(long memberId) throws SQLException {
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM posts WHERE member_id = ? AND deleted_at IS NULL AND max_stage > owner_seen_stage")) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** 보관함을 봤으니 지금까지 차오른 단계는 확인한 것으로 */
    public void markOwnerSeen(long memberId) throws SQLException {
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(
                "UPDATE posts SET owner_seen_stage = max_stage WHERE member_id = ? AND max_stage > owner_seen_stage")) {
            ps.setLong(1, memberId);
            ps.executeUpdate();
        }
    }

    /** 내가 응원한 글 (보관함) */
    public List<Post> findCheeredBy(long memberId, int limit) throws SQLException {
        String sql = "SELECT p.*, CONCAT(r.sido, ' ', r.sigungu, ' ', r.dong) AS origin_name "
                + "FROM cheers ch JOIN posts p ON p.id = ch.post_id JOIN regions r ON r.region_code = p.origin_region_code "
                + "WHERE ch.member_id = ? AND p.deleted_at IS NULL AND p.hidden = FALSE ORDER BY ch.created_at DESC LIMIT ?";
        try (Connection c = DBUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            ps.setInt(2, limit);
            List<Post> list = new java.util.ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        }
    }

    private static Post map(ResultSet rs) throws SQLException {
        Post p = new Post();
        p.setId(rs.getLong("id"));
        p.setMemberId(rs.getLong("member_id"));
        p.setOriginRegionCode(rs.getString("origin_region_code"));
        p.setOriginRegionName(rs.getString("origin_name"));
        p.setContent(rs.getString("content"));
        p.setMaxStage(rs.getInt("max_stage"));
        p.setSpreadBlocked(rs.getBoolean("spread_blocked"));
        p.setHidden(rs.getBoolean("hidden"));
        p.setAudience1(rs.getInt("audience_1"));
        p.setAudience2(rs.getInt("audience_2"));
        p.setAudience3(rs.getInt("audience_3"));
        p.setEntryHalf(rs.getDouble("entry_half"));
        p.setEntryGibbous(rs.getDouble("entry_gibbous"));
        p.setEntryFull(rs.getDouble("entry_full"));
        p.setCreatedAt(toLdt(rs.getTimestamp("created_at")));
        p.setUpdatedAt(toLdt(rs.getTimestamp("updated_at")));
        p.setDeletedAt(toLdt(rs.getTimestamp("deleted_at")));
        p.setOwnerSeenStage(rs.getInt("owner_seen_stage"));
        return p;
    }

    private static java.time.LocalDateTime toLdt(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }

    /**
     * 글 지우기 (내 글만). 실제로 지우지 않고 deleted_at 만 적어 둔다 → 모든 목록·지도·통계 쿼리가 deleted_at IS NULL 로 거른다.
     * 응원·신고·댓글 기록은 남아 있어 다른 계산이 깨지지 않는다.
     * @return 지웠으면 true (남의 글이거나 이미 지운 글이면 false)
     */
    public boolean softDelete(long postId, long memberId) throws SQLException {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE posts SET deleted_at = NOW() WHERE id = ? AND member_id = ? AND deleted_at IS NULL")) {
            ps.setLong(1, postId);
            ps.setLong(2, memberId);
            return ps.executeUpdate() == 1;
        }
    }
}
