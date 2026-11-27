package com.boreumdal.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.boreumdal.dao.CheerDAO;
import com.boreumdal.dao.PostDAO;
import com.boreumdal.dao.RegionDAO;
import com.boreumdal.dao.ShapeDAO;
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;
import com.boreumdal.model.RegionShape;
import com.boreumdal.model.Stage;

/**
 * 마음 지도. 지역마다 "지금 떠 있는 달"을 모아 보여 준다.
 * - 전국 보기: 시도 17곳. 글이 처음 떠오른 동(origin)의 시도 코드(앞 2자리)로 묶는다.
 * - 우리 동네 보기: 내 동이 속한 시군구(앞 5자리)의 읍면동. 내 가장 최근 글이 어디까지 보이는지도 겹쳐 보여 준다.
 * 글 내용은 지도에 싣지 않고 숫자만 싣는다(익명 글을 지역으로 좁혀 보지 못하게).
 */
public class MapService {

    /** 지도 위 지역 하나의 집계 */
    public static class Area {
        public String code;
        public String name;
        public double x, y;          // 중심 (UTM-K)
        public int active;           // 지금 떠 있는 달 수
        public int best;             // 가장 밝은 달의 단계 (0 = 떠 있는 달 없음)
        public int cheersToday;      // 최근 24시간 응원 수
        public int myReach;          // 우리 동네 보기: 내 최근 글이 이 동에 처음 보이는 단계 (0 = 범위 밖)
        public boolean mine;         // 우리 동네 보기: 내 동
        public long population;      // 주민등록 인구 (SGIS, 최신 기준연도)
        public double per100k;       // 주민 10만 명당 지금 떠 있는 달 (참여율이 아님: 회원·글 수가 인구에 비례하지 않음)
        public transient String path;   // transient: JSON(달 정보)에는 안 싣고 JSP가 SVG로 직접 그림

        // JSP(EL)는 필드가 아니라 getter로 읽는다
        public String getCode() { return code; }
        public String getName() { return name; }
        public int getActive() { return active; }
        public int getBest() { return best; }
        public int getMyReach() { return myReach; }
        public boolean isMine() { return mine; }
        public String getPath() { return path; }
        public long getPopulation() { return population; }
    }

    /**
     * @param arrived 우리 동네 보기: 다른 동에서 떠올라 지금 내 동까지 퍼져 온 달 수 (도달 지역 기준 지표)
     */
    public record MapData(List<Area> areas, double minX, double minY, double width, double height,
                          String outline, int totalActive, Post myLatest, int arrived, int baseYear) {
    }

    /** 오래된 글은 응원 없이 24시간이면 저물고, 응원이 이어져도 보통 며칠이라 2주 안 글만 본다 */
    private static final int LOOKBACK_DAYS = 14;

    private final ShapeDAO shapeDAO = new ShapeDAO();
    private final PostDAO postDAO = new PostDAO();
    private final CheerDAO cheerDAO = new CheerDAO();
    private final RegionDAO regionDAO = new RegionDAO();

    public MapData nation() throws SQLException {
        return build(shapeDAO.findByLevel(1), 2, null, null);
    }

    /** 내 동이 속한 시군구(또는 일반구). 동네를 안 정했으면 null */
    public MapData local(Member me) throws SQLException {
        if (me == null || me.getRegionCode() == null) return null;
        String parent = me.getRegionCode().substring(0, 5);
        List<RegionShape> dongs = shapeDAO.findChildren(parent);
        if (dongs.isEmpty()) return null;
        RegionShape outline = shapeDAO.findByCode(parent);
        return build(dongs, 8, me, outline == null ? null : outline.svgPath());
    }

    private MapData build(List<RegionShape> shapes, int codeLen, Member me, String outline) throws SQLException {
        LocalDateTime now = cheerDAO.now();
        Map<String, Area> areas = new LinkedHashMap<>();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (RegionShape s : shapes) {
            Area a = new Area();
            a.code = s.code();
            a.name = s.name();
            a.x = s.centerX();
            a.y = s.centerY();
            a.path = s.svgPath();
            a.mine = me != null && s.code().equals(me.getRegionCode());
            areas.put(s.code(), a);
            // 경로 글자에서 범위를 읽는다 (x, -y 정수 쌍)
            for (String tok : s.svgPath().split("[MLZ]")) {
                if (tok.isBlank()) continue;
                String[] v = tok.trim().split(" ");
                double x = Double.parseDouble(v[0]), y = Double.parseDouble(v[1]);
                minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                minY = Math.min(minY, y); maxY = Math.max(maxY, y);
            }
        }

        List<Post> posts = postDAO.findCreatedBetween(now.minusDays(LOOKBACK_DAYS), now.plusSeconds(1), 0);
        List<Long> ids = new ArrayList<>();
        for (Post p : posts) ids.add(p.getId());
        Map<Long, List<LocalDateTime>> cheers = cheerDAO.findTimesByPosts(ids);
        int total = 0, arrived = 0;
        Post myLatest = null;
        List<Long> activeIds = new ArrayList<>();
        Map<Long, Post> activeById = new java.util.HashMap<>();
        for (Post p : posts) {
            List<LocalDateTime> times = cheers.getOrDefault(p.getId(), List.of());
            MoonState.apply(p, times, now);
            if (p.isExpired()) continue;
            activeIds.add(p.getId());
            activeById.put(p.getId(), p);
            if (me != null && p.getMemberId() == me.getId() && myLatest == null) myLatest = p;  // 최신순으로 읽었음
            Area a = areas.get(p.getOriginRegionCode().substring(0, codeLen));
            if (a == null) continue;
            a.active++;
            total++;
            a.best = Math.max(a.best, p.getCurrentStage().getLevel());
            for (LocalDateTime t : times) if (t.isAfter(now.minusHours(24))) a.cheersToday++;
        }
        if (myLatest != null) {
            Map<String, Integer> reach = postDAO.reachMap(myLatest.getId());
            int stage = myLatest.getCurrentStage().getLevel();
            for (Area a : areas.values()) {
                Integer r = reach.get(a.code);
                if (r != null && (stage == Stage.FULL.getLevel() || r <= stage)) a.myReach = r;   // 지금 보이는 곳만
            }
        }
        // API 인구와 서비스 데이터를 합친 지표: 주민 10만 명당 지금 떠 있는 달
        // (1만 명당으로 하면 시도 단위에서 0.0이 많아 구분이 안 됨 → 10만 명당, 소수 둘째 자리)
        Map<String, Long> pop = regionDAO.populationBy(codeLen, me == null ? null : me.getRegionCode().substring(0, 5));
        for (Area a : areas.values()) {
            a.population = pop.getOrDefault(a.code, 0L);
            a.per100k = a.population > 0 ? Math.round(a.active * 10_000_000.0 / a.population) / 100.0 : 0;
        }
        // 다른 동에서 떠올라 지금 내 동에 보이는 달
        if (me != null) {
            for (Map.Entry<Long, Integer> e : postDAO.reachOfRegion(activeIds, me.getRegionCode()).entrySet()) {
                Post p = activeById.get(e.getKey());
                int st = p.getCurrentStage().getLevel();
                if (!p.getOriginRegionCode().equals(me.getRegionCode()) && (st == 4 || e.getValue() <= st)) arrived++;
            }
        }
        // 큰 지역을 먼저 그려야 그 안에 둘러싸인 작은 지역(경기도 안의 서울 등)이 가려지지 않는다
        List<Area> ordered = new ArrayList<>(areas.values());
        ordered.sort((p, q) -> Integer.compare(q.path.length(), p.path.length()));
        double pad = Math.max(maxX - minX, maxY - minY) * 0.03;
        return new MapData(ordered, minX - pad, minY - pad,
                maxX - minX + 2 * pad, maxY - minY + 2 * pad, outline, total, myLatest, arrived, regionDAO.latestBaseYear());
    }
}
